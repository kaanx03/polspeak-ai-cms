package com.polspeak.ai.generation.application;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.budget.domain.BudgetSpentException;
import com.polspeak.ai.budget.domain.JobLimitReachedException;
import com.polspeak.ai.budget.domain.JobLimiter;
import com.polspeak.ai.budget.domain.TokenBuckets;
import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import com.polspeak.ai.generation.domain.GenerationSettings;
import com.polspeak.ai.generation.events.GenerationRequested;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Accepts a request for a lesson; a worker does the rest. */
@Service
public class RequestGenerationUseCase {

  private final GenerationJobRepository jobs;
  private final TokenBuckets buckets;
  private final TokenCost cost;
  private final JobLimiter limiter;
  private final EventPublisher events;
  private final AiProperties properties;
  private final Clock clock;

  RequestGenerationUseCase(
      GenerationJobRepository jobs,
      TokenBuckets buckets,
      TokenCost cost,
      JobLimiter limiter,
      EventPublisher events,
      AiProperties properties,
      Clock clock) {
    this.jobs = jobs;
    this.buckets = buckets;
    this.cost = cost;
    this.limiter = limiter;
    this.events = events;
    this.properties = properties;
    this.clock = clock;
  }

  @Transactional
  public GenerationJob request(UUID teacher, GenerationSettings settings) {
    if (settings.moduleTypes().stream().distinct().count() < settings.moduleTypes().size()) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Each kind of module can be chosen once.");
    }
    Instant now = clock.instant();
    // The budget comes first: only a request that is accepted counts for the limit.
    var smallest =
        LessonPrompt.lesson(
            settings.level(),
            settings.moduleTypes(),
            "",
            List.of(),
            settings.note(),
            LessonTokens.of(settings.length(), properties));
    Duration wait = buckets.waitFor(teacher, smallest.largestCost(cost), now);
    if (!wait.isZero()) {
      throw new BudgetSpentException(wait);
    }
    Duration pause = limiter.tryAccept(teacher, now);
    if (!pause.isZero()) {
      throw new JobLimitReachedException(pause);
    }
    var job = jobs.save(new GenerationJob(UUID.randomUUID(), teacher, settings, now));
    events.publish(
        "generation.requested", job.getId(), teacher, new GenerationRequested(job.getId()));
    return job;
  }
}
