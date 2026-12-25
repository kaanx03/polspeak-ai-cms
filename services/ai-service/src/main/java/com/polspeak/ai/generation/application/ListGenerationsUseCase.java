package com.polspeak.ai.generation.application;

import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import com.polspeak.ai.generation.domain.GenerationStatus;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

/** Lists the teacher's own requests, newest first. */
@Service
public class ListGenerationsUseCase {

  private final GenerationJobRepository jobs;

  ListGenerationsUseCase(GenerationJobRepository jobs) {
    this.jobs = jobs;
  }

  public Page<GenerationJob> list(
      UUID teacher, @Nullable GenerationStatus status, int page, int size) {
    var newestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));
    var request = PageRequest.of(page, size, newestFirst);
    return status == null
        ? jobs.findByOwnerId(teacher, request)
        : jobs.findByOwnerIdAndStatus(teacher, status, request);
  }
}
