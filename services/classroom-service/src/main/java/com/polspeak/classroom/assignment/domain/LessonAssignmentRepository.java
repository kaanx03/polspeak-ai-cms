package com.polspeak.classroom.assignment.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonAssignmentRepository extends JpaRepository<LessonAssignment, UUID> {

  List<LessonAssignment> findTop1000ByOwnerIdOrderBySharedAtDesc(UUID ownerId);

  List<LessonAssignment> findTop1000ByOwnerIdAndLessonIdOrderBySharedAtDesc(
      UUID ownerId, UUID lessonId);

  List<LessonAssignment> findTop1000ByStudentIdOrderBySharedAtDesc(UUID studentId);

  Optional<LessonAssignment> findByStudentIdAndLessonId(UUID studentId, UUID lessonId);

  List<LessonAssignment> findByOwnerIdAndLessonId(UUID ownerId, UUID lessonId);

  List<LessonAssignment> findByStudentId(UUID studentId);
}
