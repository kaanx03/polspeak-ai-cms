package com.polspeak.classroom.assignment.application;

import com.polspeak.classroom.assignment.domain.LessonAssignment;
import com.polspeak.classroom.assignment.domain.LessonAssignmentRepository;
import com.polspeak.classroom.assignment.domain.LessonContent;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** No transaction is open while content-service is called. */
@Service
public class AssignLessonUseCase {

  private final LessonAssignmentRepository assignments;
  private final LessonContent content;
  private final StudentAccess students;
  private final AssignmentAnnouncements announcements;
  private final TransactionTemplate transaction;
  private final Clock clock;

  AssignLessonUseCase(
      LessonAssignmentRepository assignments,
      LessonContent content,
      StudentAccess students,
      AssignmentAnnouncements announcements,
      PlatformTransactionManager transactions,
      Clock clock) {
    this.assignments = assignments;
    this.content = content;
    this.students = students;
    this.announcements = announcements;
    this.transaction = new TransactionTemplate(transactions);
    this.clock = clock;
  }

  /** Repeating the request changes nothing. */
  public LessonAssignment assign(UUID ownerId, UUID studentId, UUID lessonId) {
    students.ofTeacher(ownerId, studentId);
    Optional<LessonAssignment> existing =
        assignments.findByStudentIdAndLessonId(studentId, lessonId);
    if (existing.isPresent() && existing.get().isAvailable()) {
      return existing.get();
    }
    String title = publishedTitle(lessonId, ownerId);
    try {
      return transaction.execute(_ -> save(ownerId, studentId, lessonId, title));
    } catch (DataIntegrityViolationException e) {
      // the same request at the same moment has stored it
      return assignments.findByStudentIdAndLessonId(studentId, lessonId).orElseThrow(() -> e);
    }
  }

  private String publishedTitle(UUID lessonId, UUID ownerId) {
    Optional<LessonContent.Summary> found;
    try {
      found = content.find(lessonId, ownerId);
    } catch (LessonContent.UnavailableException e) {
      throw new ProblemException(
          HttpStatus.SERVICE_UNAVAILABLE,
          "The lesson could not be checked, so it was not assigned. Please try again.");
    }
    var lesson =
        found
            .filter(l -> l.ownerId().equals(ownerId))
            .orElseThrow(
                () -> new ProblemException(HttpStatus.NOT_FOUND, "This lesson does not exist."));
    if (!lesson.published()) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "Only a published lesson can be assigned.");
    }
    return lesson.title();
  }

  private LessonAssignment save(UUID ownerId, UUID studentId, UUID lessonId, String title) {
    Student student = students.ofTeacher(ownerId, studentId);
    Optional<LessonAssignment> existing =
        assignments.findByStudentIdAndLessonId(studentId, lessonId);
    if (existing.isPresent() && existing.get().isAvailable()) {
      return existing.get();
    }
    LessonAssignment assignment =
        existing.orElseGet(
            () ->
                new LessonAssignment(
                    UUID.randomUUID(), ownerId, studentId, lessonId, title, clock.instant()));
    assignment.renew(title, clock.instant());
    announcements.publish("lesson.assigned", assignment, student);
    return assignments.saveAndFlush(assignment);
  }
}
