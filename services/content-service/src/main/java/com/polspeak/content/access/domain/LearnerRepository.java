package com.polspeak.content.access.domain;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** The copy of the learners of classroom-service. */
public interface LearnerRepository extends JpaRepository<Learner, UUID> {}
