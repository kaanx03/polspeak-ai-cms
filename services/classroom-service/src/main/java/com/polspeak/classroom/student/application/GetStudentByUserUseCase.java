package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.web.CurrentUser;
import com.polspeak.common.web.ProblemException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetStudentByUserUseCase {

  private final StudentRepository students;

  GetStudentByUserUseCase(StudentRepository students) {
    this.students = students;
  }

  @Transactional(readOnly = true)
  public Student get(CurrentUser user, UUID userId) {
    return students
        .findByUserId(userId)
        .filter(
            s ->
                StudentAccess.isStudent(user)
                    ? userId.equals(user.id())
                    : s.getOwnerId().equals(user.id()))
        .orElseThrow(
            () -> new ProblemException(HttpStatus.NOT_FOUND, "This student does not exist."));
  }
}
