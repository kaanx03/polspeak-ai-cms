package com.polspeak.ai.editor.application;

import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.budget.domain.UsageRecord;
import com.polspeak.ai.budget.domain.UsageRecordRepository;
import com.polspeak.ai.budget.domain.UsageResult;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonModels;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import com.polspeak.ai.quality.domain.Draft;
import com.polspeak.ai.quality.domain.LevelEstimate;
import com.polspeak.ai.quality.domain.LevelEstimator;
import com.polspeak.ai.quality.domain.LevelText;
import com.polspeak.ai.quality.domain.QualityGate;
import com.polspeak.ai.quality.domain.Rejection;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * One call for one module while the teacher waits. It has the budget, checks and time limit of a
 * whole lesson, and saves nothing but the usage.
 */
@Service
public class AskForModuleUseCase {

  /** A module to offer, with its level if it has enough words to tell. */
  public record Suggestion(LessonModule module, @Nullable LevelEstimate estimate) {}

  private final LessonModels models;
  private final QualityGate gate;
  private final LevelEstimator estimator;
  private final UsageRecordRepository usage;
  private final TokenCost cost;
  private final Clock clock;

  AskForModuleUseCase(
      LessonModels models,
      QualityGate gate,
      LevelEstimator estimator,
      UsageRecordRepository usage,
      TokenCost cost,
      Clock clock) {
    this.models = models;
    this.gate = gate;
    this.estimator = estimator;
    this.usage = usage;
    this.cost = cost;
    this.clock = clock;
  }

  /**
   * Asks for a module.
   *
   * @param target the level the result must have
   */
  public Suggestion ask(UUID teacher, LessonPrompt prompt, Draft target) {
    LessonModel model = models.forTeacher(teacher);
    var start = clock.instant();
    ModelReply reply;
    try {
      reply = model.generate(prompt);
    } catch (ProviderUnavailableException e) {
      record(teacher, model, model.model(), 0, 0, start, UsageResult.UNAVAILABLE);
      throw new ProblemException(
          HttpStatus.SERVICE_UNAVAILABLE, "The AI is not available now. Please try again later.");
    } catch (ModelOutputException e) {
      record(
          teacher,
          model,
          model.model(),
          e.inputTokens(),
          e.outputTokens(),
          start,
          UsageResult.UNUSABLE);
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "The AI gave no usable answer. Please try again.");
    }
    List<LessonModule> modules = reply.content().repaired().modules();
    var rejection =
        gate.check(new Draft(modules, target.level(), target.requestedTypes()), _ -> {});
    boolean accepted = rejection.isEmpty() && modules.size() == 1;
    record(
        teacher,
        model,
        reply.model(),
        reply.inputTokens(),
        reply.outputTokens(),
        start,
        accepted ? UsageResult.ACCEPTED : UsageResult.REJECTED);
    if (!accepted) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT,
          "The suggestion did not pass the checks. "
              + rejection.map(Rejection::reason).orElse("More than one module came back."));
    }
    LessonModule module = modules.getFirst();
    return new Suggestion(
        module, LevelText.judgeable(modules).flatMap(estimator::estimate).orElse(null));
  }

  private void record(
      UUID teacher,
      LessonModel model,
      String answeredBy,
      long input,
      long output,
      Instant start,
      UsageResult result) {
    var now = clock.instant();
    var call =
        new UsageRecord.Call(
            model.provider(), answeredBy, input, output, Duration.between(start, now));
    usage.save(new UsageRecord(teacher, null, call, cost, result, now));
  }
}
