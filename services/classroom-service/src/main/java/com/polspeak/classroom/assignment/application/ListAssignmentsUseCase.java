package com.polspeak.classroom.assignment.application;

import com.polspeak.classroom.assignment.domain.LessonAssignment;
import com.polspeak.classroom.assignment.domain.LessonAssignmentRepository;
import com.polspeak.classroom.student.application.StudentAccess;
import com.polspeak.common.web.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListAssignmentsUseCase {

  private final LessonAssignmentRepository assignments;
  private final StudentAccess students;

  ListAssignmentsUseCase(LessonAssignmentRepository assignments, StudentAccess students) {
    this.assignments = assignments;
    this.students = students;
  }

  @Transactional(readOnly = true)
  public List<LessonAssignment> list(
      CurrentUser user, @Nullable UUID studentId, @Nullable UUID lessonId) {
    UUID student = studentId;
    if (StudentAccess.isStudent(user)) {
      student =
          studentId == null
              ? students.ofLogin(user.id()).getId()
              : students.visible(user, studentId).getId();
    } else if (studentId != null) {
      students.ofTeacher(user.id(), studentId);
    }
    if (student != null) {
      return assignments.findTop1000ByStudentIdOrderBySharedAtDesc(student).stream()
          .filter(a -> lessonId == null || lessonId.equals(a.getLessonId()))
          .toList();
    }
    return lessonId != null
        ? assignments.findTop1000ByOwnerIdAndLessonIdOrderBySharedAtDesc(user.id(), lessonId)
        : assignments.findTop1000ByOwnerIdOrderBySharedAtDesc(user.id());
  }
}
