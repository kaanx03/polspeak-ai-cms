package com.polspeak.classroom.schedule.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScheduledLessonRepository extends JpaRepository<ScheduledLesson, UUID> {

  List<ScheduledLesson> findByOwnerId(UUID ownerId);

  Optional<ScheduledLesson> findByIdAndOwnerId(UUID id, UUID ownerId);

  List<ScheduledLesson> findByStudentId(UUID studentId);

  List<ScheduledLesson> findByGroupId(UUID groupId);
}
