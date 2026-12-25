package com.polspeak.classroom.student.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupRepository extends JpaRepository<Group, UUID> {

  List<Group> findByOwnerId(UUID ownerId);

  Optional<Group> findByIdAndOwnerId(UUID id, UUID ownerId);

  long countByOwnerId(UUID ownerId);
}
