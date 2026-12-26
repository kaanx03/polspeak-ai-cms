package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.common.web.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetHomeworkUseCase {

  private final HomeworkAccess access;

  GetHomeworkUseCase(HomeworkAccess access) {
    this.access = access;
  }

  @Transactional(readOnly = true)
  public Homework get(CurrentUser user, UUID homeworkId) {
    return access.visible(user, homeworkId);
  }
}
