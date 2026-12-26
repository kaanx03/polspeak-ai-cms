package com.polspeak.classroom.student.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, UUID> {

  List<Student> findByOwnerId(UUID ownerId);

  List<Student> findByOwnerIdAndGroupId(UUID ownerId, UUID groupId);

  Optional<Student> findByIdAndOwnerId(UUID id, UUID ownerId);

  Optional<Student> findByUserId(UUID userId);

  long countByOwnerId(UUID ownerId);
}
