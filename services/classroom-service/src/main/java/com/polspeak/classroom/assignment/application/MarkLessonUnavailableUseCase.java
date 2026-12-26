package com.polspeak.classroom.assignment.application;

import com.polspeak.classroom.assignment.domain.LessonAssignment;
import com.polspeak.classroom.assignment.domain.LessonAssignmentRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarkLessonUnavailableUseCase {

  private final LessonAssignmentRepository assignments;

  MarkLessonUnavailableUseCase(LessonAssignmentRepository assignments) {
    this.assignments = assignments;
  }

  @Transactional
  public void mark(UUID ownerId, UUID lessonId) {
    assignments
        .findByOwnerIdAndLessonId(ownerId, lessonId)
        .forEach(LessonAssignment::markUnavailable);
  }
}
