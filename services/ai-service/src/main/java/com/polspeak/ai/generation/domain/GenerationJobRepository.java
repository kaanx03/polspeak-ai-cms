package com.polspeak.ai.generation.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GenerationJobRepository extends JpaRepository<GenerationJob, UUID> {

  Optional<GenerationJob> findByIdAndOwnerId(UUID id, UUID ownerId);

  Page<GenerationJob> findByOwnerId(UUID ownerId, Pageable page);

  Page<GenerationJob> findByOwnerIdAndStatus(UUID ownerId, GenerationStatus status, Pageable page);

  /** Deferred jobs whose pause is over, and running ones without progress. */
  @Query(
      """
      select j.id from GenerationJob j
      where (j.status = com.polspeak.ai.generation.domain.GenerationStatus.DEFERRED
              and j.nextTryAt <= :now)
         or (j.status = com.polspeak.ai.generation.domain.GenerationStatus.RUNNING
              and j.updatedAt < :staleBefore)
      order by j.createdAt
      """)
  List<UUID> findDue(Instant now, Instant staleBefore, Limit limit);
}
