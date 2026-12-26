package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentData;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.classroom.student.events.LearnerDeletedPayload;
import com.polspeak.common.events.EventPublisher;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteStudentUseCase {

  private final StudentAccess access;
  private final StudentRepository students;
  private final List<StudentData> data;
  private final EventPublisher events;

  DeleteStudentUseCase(
      StudentAccess access,
      StudentRepository students,
      List<StudentData> data,
      EventPublisher events) {
    this.access = access;
    this.students = students;
    this.data = data;
    this.events = events;
  }

  @Transactional
  public void delete(UUID ownerId, UUID studentId) {
    Student student = access.ofTeacher(ownerId, studentId);
    data.forEach(area -> area.eraseStudent(studentId));
    students.delete(student);
    events.publish(
        "learner.deleted",
        studentId,
        ownerId,
        new LearnerDeletedPayload(studentId, ownerId, student.getUserId()));
  }
}
