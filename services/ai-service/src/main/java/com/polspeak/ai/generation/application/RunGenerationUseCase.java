package com.polspeak.ai.generation.application;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.budget.domain.BudgetSpentException;
import com.polspeak.ai.budget.domain.BudgetUnavailableException;
import com.polspeak.ai.budget.domain.ReservationTooLargeException;
import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.budget.domain.UsageRecord;
import com.polspeak.ai.budget.domain.UsageRecordRepository;
import com.polspeak.ai.budget.domain.UsageResult;
import com.polspeak.ai.generation.domain.ContentUnavailableException;
import com.polspeak.ai.generation.domain.ContextPacker;
import com.polspeak.ai.generation.domain.Excerpt;
import com.polspeak.ai.generation.domain.GenerationAttempt;
import com.polspeak.ai.generation.domain.GenerationAttemptRepository;
import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import com.polspeak.ai.generation.domain.GenerationSettings;
import com.polspeak.ai.generation.domain.GenerationStep;
import com.polspeak.ai.generation.domain.RetryPolicy;
import com.polspeak.ai.generation.domain.SimilarLessons;
import com.polspeak.ai.generation.domain.Topic;
import com.polspeak.ai.generation.domain.TopicSource;
import com.polspeak.ai.module.domain.LessonContent;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonModels;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import com.polspeak.ai.quality.domain.CheckKind;
import com.polspeak.ai.quality.domain.Draft;
import com.polspeak.ai.quality.domain.QualityGate;
import com.polspeak.ai.quality.domain.Rejection;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

/**
 * The work of one job. No database transaction is open while it waits for another system; each
 * change of the job is saved on its own.
 */
@Service
public class RunGenerationUseCase {

  private static final Logger LOG = LoggerFactory.getLogger(RunGenerationUseCase.class);

  private final GenerationJobRepository jobs;
  private final GenerationAttemptRepository attempts;
  private final UsageRecordRepository usage;
  private final TopicSource topics;
  private final SimilarLessons lessons;
  private final ContextPacker packer;
  private final LessonModels models;
  private final QualityGate gate;
  private final TokenCost cost;
  private final RetryPolicy retries;
  private final CompleteGenerationUseCase complete;
  private final FailGenerationUseCase fail;
  private final AiProperties properties;
  private final Clock clock;

  RunGenerationUseCase(
      GenerationJobRepository jobs,
      GenerationAttemptRepository attempts,
      UsageRecordRepository usage,
      TopicSource topics,
      SimilarLessons lessons,
      ContextPacker packer,
      LessonModels models,
      QualityGate gate,
      TokenCost cost,
      RetryPolicy retries,
      CompleteGenerationUseCase complete,
      FailGenerationUseCase fail,
      AiProperties properties,
      Clock clock) {
    this.jobs = jobs;
    this.attempts = attempts;
    this.usage = usage;
    this.topics = topics;
    this.lessons = lessons;
    this.packer = packer;
    this.models = models;
    this.gate = gate;
    this.cost = cost;
    this.retries = retries;
    this.complete = complete;
    this.fail = fail;
    this.properties = properties;
    this.clock = clock;
  }

  /** Does nothing if the job does not exist, is finished or is being worked on. */
  public void run(UUID jobId) {
    Optional<GenerationJob> found =
        jobs.findById(jobId)
            .filter(j -> j.canBeTaken(clock.instant(), properties.generation().staleAfter()));
    if (found.isEmpty()) {
      return;
    }
    var work = new Work(found.get());
    try {
      work.job.take(clock.instant());
      work.save();
      work.generate();
    } catch (OptimisticLockingFailureException e) {
      LOG.info("Job {} is being worked on elsewhere", jobId);
    } catch (ContentUnavailableException e) {
      work.defer("The topics and lessons could not be read for too long.");
    } catch (ProviderUnavailableException | BudgetUnavailableException e) {
      LOG.warn("Job {} waits: {}", jobId, e.getMessage());
      work.defer("The AI provider was not available for too long.");
    } catch (BudgetSpentException | ReservationTooLargeException e) {
      work.fail(String.valueOf(e.getMessage()));
    } catch (RuntimeException e) {
      LOG.error("Job {} failed unexpectedly", jobId, e);
      work.defer("Something went wrong while the lesson was generated.");
    }
  }

  /** The job as this worker last saved it. */
  private final class Work {

    private GenerationJob job;

    Work(GenerationJob job) {
      this.job = job;
    }

    void save() {
      job = jobs.save(job);
    }

    private void progress(GenerationStep step) {
      job.progress(step, clock.instant());
      save();
    }

    void generate() {
      GenerationSettings settings = job.settings();
      Optional<Topic> topic = topics.find(settings.topicId(), job.getOwnerId());
      if (topic.isEmpty()) {
        fail("This topic does not exist.");
        return;
      }
      job.topicFound(topic.get().title());
      var first = prompt(settings, topic.get());
      LessonModel model = models.forTeacher(job.getOwnerId());
      while (job.hasAttemptsLeft()) {
        progress(GenerationStep.GENERATING);
        int number = job.getAttempts() + 1;
        var history = attempts.findByJobIdOrderByNumber(job.getId());
        String problem = history.isEmpty() ? null : history.getLast().getReason();
        if (attempt(model, first.again(number, problem), number)) {
          return;
        }
      }
      fail(report());
    }

    private LessonPrompt prompt(GenerationSettings settings, Topic topic) {
      Stream<String> facts =
          Stream.of(topic.category(), topic.description()).flatMap(Stream::ofNullable);
      Stream<String> excerpts =
          packer.pack(similarLessons(topic)).stream().map(e -> e.title() + "\n" + e.text());
      return LessonPrompt.lesson(
          settings.level(),
          settings.moduleTypes(),
          topic.title(),
          Stream.concat(facts, excerpts).toList(),
          settings.note(),
          LessonTokens.of(settings.length(), properties));
    }

    /** They only improve the lesson, so it is also written without them. */
    private List<Excerpt> similarLessons(Topic topic) {
      try {
        return lessons.find(
            job.getOwnerId(),
            topic.title() + "\n" + Objects.requireNonNullElse(topic.description(), ""));
      } catch (ContentUnavailableException e) {
        LOG.warn("Job {} continues without similar lessons: {}", job.getId(), e.getMessage());
        return List.of();
      }
    }

    /** Whether the answer passed and the job is completed. */
    private boolean attempt(LessonModel model, LessonPrompt prompt, int number) {
      var start = clock.instant();
      ModelReply reply;
      try {
        reply = model.generate(prompt);
      } catch (ProviderUnavailableException e) {
        record(
            model,
            model.model(),
            0,
            0,
            Duration.between(start, clock.instant()),
            UsageResult.UNAVAILABLE);
        throw e;
      } catch (ModelOutputException e) {
        record(
            model,
            model.model(),
            e.inputTokens(),
            e.outputTokens(),
            Duration.between(start, clock.instant()),
            UsageResult.UNUSABLE);
        note(number, null, String.valueOf(e.getMessage()));
        return false;
      }
      Duration duration = Duration.between(start, clock.instant());
      LessonContent content = reply.content().repaired();
      var draft =
          new Draft(content.modules(), prompt.level(), prompt.moduleTypes(), job.getOwnerId());
      Optional<Rejection> rejection;
      try {
        rejection = gate.check(draft, this::checking);
      } catch (ContentUnavailableException e) {
        // The answer is lost, but its cost is not.
        record(
            model,
            reply.model(),
            reply.inputTokens(),
            reply.outputTokens(),
            duration,
            UsageResult.UNUSABLE);
        throw e;
      }
      record(
          model,
          reply.model(),
          reply.inputTokens(),
          reply.outputTokens(),
          duration,
          rejection.isPresent() ? UsageResult.REJECTED : UsageResult.ACCEPTED);
      if (rejection.isPresent()) {
        note(number, rejection.get().check(), rejection.get().reason());
        return false;
      }
      job.attemptMade();
      attempts.save(new GenerationAttempt(job.getId(), number, null, null, clock.instant()));
      progress(GenerationStep.SAVING);
      complete.complete(job, content);
      return true;
    }

    private void checking(CheckKind check) {
      progress(
          switch (check) {
            case STRUCTURE -> GenerationStep.CHECKING_STRUCTURE;
            case SAFETY -> GenerationStep.CHECKING_SAFETY;
            case LEVEL -> GenerationStep.CHECKING_LEVEL;
            case SIMILARITY -> GenerationStep.CHECKING_SIMILARITY;
          });
    }

    private void note(int number, @Nullable CheckKind check, String reason) {
      job.attemptMade();
      attempts.save(
          new GenerationAttempt(
              job.getId(), number, check == null ? null : check.name(), reason, clock.instant()));
      save();
    }

    private void record(
        LessonModel model,
        String answeredBy,
        long input,
        long output,
        Duration duration,
        UsageResult result) {
      var call = new UsageRecord.Call(model.provider(), answeredBy, input, output, duration);
      usage.save(
          new UsageRecord(job.getOwnerId(), job.getId(), call, cost, result, clock.instant()));
    }

    private String report() {
      return "No lesson passed the checks. "
          + attempts.findByJobIdOrderByNumber(job.getId()).stream()
              .map(a -> "Attempt " + a.getNumber() + ": " + a.getReason())
              .collect(Collectors.joining(" "));
    }

    void fail(String reason) {
      fail.fail(job, reason);
    }

    void defer(String reasonIfTooLong) {
      // Another worker may have changed the job, so it is read again.
      job = jobs.findById(job.getId()).orElseThrow();
      if (job.defer(retries, clock.instant())) {
        save();
      } else {
        fail(reasonIfTooLong);
      }
    }
  }
}
