package com.polspeak.ai.generation.application;

import com.polspeak.ai.generation.domain.GenerationJobRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Remembers which lesson was saved for a job. */
@Service
public class LinkDraftUseCase {

  private final GenerationJobRepository jobs;

  LinkDraftUseCase(GenerationJobRepository jobs) {
    this.jobs = jobs;
  }

  @Transactional
  public void link(UUID jobId, UUID ownerId, UUID lessonId) {
    jobs.findByIdAndOwnerId(jobId, ownerId).ifPresent(job -> job.draftSaved(lessonId));
  }
}
