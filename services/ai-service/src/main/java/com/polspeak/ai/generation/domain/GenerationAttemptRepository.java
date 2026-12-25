package com.polspeak.ai.generation.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenerationAttemptRepository extends JpaRepository<GenerationAttempt, UUID> {

  List<GenerationAttempt> findByJobIdOrderByNumber(UUID jobId);
}
