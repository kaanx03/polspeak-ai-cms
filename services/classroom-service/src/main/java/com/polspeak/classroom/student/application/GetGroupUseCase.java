package com.polspeak.classroom.student.application;

import com.polspeak.classroom.student.domain.Group;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetGroupUseCase {

  private final StudentAccess access;

  GetGroupUseCase(StudentAccess access) {
    this.access = access;
  }

  @Transactional(readOnly = true)
  public Group get(UUID ownerId, UUID groupId) {
    return access.groupOfTeacher(ownerId, groupId);
  }
}
