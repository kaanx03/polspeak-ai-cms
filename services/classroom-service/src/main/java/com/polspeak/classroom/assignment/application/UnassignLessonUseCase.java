package com.polspeak.classroom.assignment.application;

import com.polspeak.classroom.assignment.domain.LessonAssignmentRepository;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.classroom.student.domain.Student;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Succeeds also if the lesson is not assigned. */
@Service
public class UnassignLessonUseCase {

  private final LessonAssignmentRepository assignments;
  private final StudentAccess students;
  private final AssignmentAnnouncements announcements;

  UnassignLessonUseCase(
      LessonAssignmentRepository assignments,
      StudentAccess students,
      AssignmentAnnouncements announcements) {
    this.assignments = assignments;
    this.students = students;
    this.announcements = announcements;
  }

  @Transactional
  public void unassign(UUID ownerId, UUID studentId, UUID lessonId) {
    Student student = students.ofTeacher(ownerId, studentId);
    assignments
        .findByStudentIdAndLessonId(studentId, lessonId)
        .ifPresent(
            assignment -> {
              assignments.delete(assignment);
              announcements.publish("lesson.unassigned", assignment, student);
            });
  }
}
