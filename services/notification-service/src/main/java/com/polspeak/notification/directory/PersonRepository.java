package com.polspeak.notification.directory;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonRepository extends JpaRepository<Person, UUID> {

  Optional<Person> findByLearnerIdAndOwnerId(UUID learnerId, UUID ownerId);

  Optional<Person> findByLearnerIdAndUserId(UUID learnerId, UUID userId);
}
