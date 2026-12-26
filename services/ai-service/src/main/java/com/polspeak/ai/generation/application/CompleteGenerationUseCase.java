package com.polspeak.ai.generation.application;

import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import com.polspeak.ai.generation.events.GenerationCompleted;
import com.polspeak.ai.module.domain.LessonContent;
import com.polspeak.common.events.EventPublisher;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Marks a job as done and announces its lesson, both or neither. */
@Service
public class CompleteGenerationUseCase {

  private final GenerationJobRepository jobs;
  private final EventPublisher events;
  private final Clock clock;

  CompleteGenerationUseCase(GenerationJobRepository jobs, EventPublisher events, Clock clock) {
    this.jobs = jobs;
    this.events = events;
    this.clock = clock;
  }

  @Transactional
  public void complete(GenerationJob job, LessonContent content) {
    job.complete(clock.instant());
    jobs.save(job);
    var settings = job.settings();
    events.publish(
        "generation.completed",
        job.getId(),
        job.getOwnerId(),
        new GenerationCompleted(
            job.getId(),
            job.getOwnerId(),
            settings.topicId(),
            settings.level(),
            content.title(),
            content.description(),
            content.modules()));
  }
}
