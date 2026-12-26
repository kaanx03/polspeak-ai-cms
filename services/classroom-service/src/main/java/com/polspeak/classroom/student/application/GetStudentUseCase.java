package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Student;
import com.polspeak.common.web.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetStudentUseCase {

  private final StudentAccess access;

  GetStudentUseCase(StudentAccess access) {
    this.access = access;
  }

  @Transactional(readOnly = true)
  public Student get(CurrentUser user, UUID studentId) {
    return access.visible(user, studentId);
  }
}
