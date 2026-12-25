package com.polspeak.ai.generation.application;

import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationStatus;
import com.polspeak.common.web.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Requests a failed lesson again with the same settings. */
@Service
public class RetryGenerationUseCase {

  private final GetGenerationUseCase find;
  private final RequestGenerationUseCase request;

  RetryGenerationUseCase(GetGenerationUseCase find, RequestGenerationUseCase request) {
    this.find = find;
    this.request = request;
  }

  @Transactional
  public GenerationJob retry(UUID teacher, UUID jobId) {
    GenerationJob failed = find.get(teacher, jobId);
    if (failed.getStatus() != GenerationStatus.FAILED) {
      throw new ProblemException(
          HttpStatus.CONFLICT, "Only a failed request can be started again.");
    }
    return request.request(teacher, failed.settings());
  }
}
