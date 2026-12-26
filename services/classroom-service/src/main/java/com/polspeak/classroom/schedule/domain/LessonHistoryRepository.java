package com.polspeak.classroom.schedule.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonHistoryRepository extends JpaRepository<LessonHistoryEntry, UUID> {

  List<LessonHistoryEntry> findTop2000ByOwnerIdOrderByDateDescCreatedAtDesc(UUID ownerId);

  List<LessonHistoryEntry> findTop2000ByStudentIdOrderByDateDescCreatedAtDesc(UUID studentId);

  List<LessonHistoryEntry> findTop2000ByGroupIdOrderByDateDescCreatedAtDesc(UUID groupId);

  List<LessonHistoryEntry> findByOwnerIdAndDateBetween(UUID ownerId, LocalDate from, LocalDate to);

  List<LessonHistoryEntry> findByOwnerIdAndLessonId(UUID ownerId, UUID lessonId);

  boolean existsByLessonIdAndDate(UUID lessonId, LocalDate date);

  List<LessonHistoryEntry> findByStudentId(UUID studentId);

  List<LessonHistoryEntry> findByGroupId(UUID groupId);
}
