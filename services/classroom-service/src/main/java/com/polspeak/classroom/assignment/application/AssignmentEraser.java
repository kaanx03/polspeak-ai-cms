package com.polspeak.classroom.assignment.application;

import com.polspeak.classroom.assignment.domain.LessonAssignmentRepository;
import com.polspeak.classroom.student.domain.StudentData;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class AssignmentEraser implements StudentData {

  private final LessonAssignmentRepository assignments;

  AssignmentEraser(LessonAssignmentRepository assignments) {
    this.assignments = assignments;
  }

  @Override
  public void eraseStudent(UUID studentId) {
    assignments.deleteAll(assignments.findByStudentId(studentId));
  }
}
