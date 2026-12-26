package com.polspeak.classroom.homework.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HomeworkRepository extends JpaRepository<Homework, UUID> {

  List<Homework> findTop1000ByOwnerIdAndStatusInOrderByCreatedAtDesc(
      UUID ownerId, Collection<HomeworkStatus> statuses);

  List<Homework> findTop1000ByStudentIdAndStatusInOrderByCreatedAtDesc(
      UUID studentId, Collection<HomeworkStatus> statuses);

  Optional<Homework> findByIdAndOwnerId(UUID id, UUID ownerId);

  Optional<Homework> findByIdAndStudentId(UUID id, UUID studentId);

  List<Homework> findByStudentId(UUID studentId);

  List<Homework> findByStatusAndDueDateAndReminderSentAtIsNull(
      HomeworkStatus status, LocalDate dueDate);
}
