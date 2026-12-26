package com.polspeak.content.access.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** The copy of the learners of classroom-service. */
public interface LearnerRepository extends JpaRepository<Learner, UUID> {

  Optional<Learner> findByUserId(UUID userId);

  boolean existsByLearnerIdAndUserId(UUID learnerId, UUID userId);
}
