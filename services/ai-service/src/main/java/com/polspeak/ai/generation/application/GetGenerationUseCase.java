package com.polspeak.ai.generation.application;

import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import com.polspeak.common.web.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Reads one of the teacher's own requests. */
@Service
public class GetGenerationUseCase {

  private final GenerationJobRepository jobs;

  GetGenerationUseCase(GenerationJobRepository jobs) {
    this.jobs = jobs;
  }

  public GenerationJob get(UUID teacher, UUID jobId) {
    return jobs.findByIdAndOwnerId(jobId, teacher)
        .orElseThrow(() ->
            new ProblemException(HttpStatus.NOT_FOUND, "This generation request does not exist."));
  }
}
