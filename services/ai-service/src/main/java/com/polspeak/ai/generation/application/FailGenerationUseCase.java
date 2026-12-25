package com.polspeak.ai.generation.application;

import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import com.polspeak.ai.generation.events.GenerationFailed;
import com.polspeak.common.events.EventPublisher;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gives a job up and announces why, both or neither. */
@Service
public class FailGenerationUseCase {

  private final GenerationJobRepository jobs;
  private final EventPublisher events;
  private final Clock clock;

  FailGenerationUseCase(GenerationJobRepository jobs, EventPublisher events, Clock clock) {
    this.jobs = jobs;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public void fail(GenerationJob job, String reason) {
    job.fail(reason, clock.instant());
    jobs.save(job);
    events.publish(
        "generation.failed",
        job.getId(),
        job.getOwnerId(),
        new GenerationFailed(
            job.getId(),
            job.getOwnerId(),
            job.getTopicTitle(),
            String.valueOf(job.getFailureReason())));
  }
}
