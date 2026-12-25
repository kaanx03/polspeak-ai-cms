package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.common.web.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WithdrawHomeworkUseCase {

  private final HomeworkAccess access;

  WithdrawHomeworkUseCase(HomeworkAccess access) {
    this.access = access;
  }

  @Transactional
  public Homework withdraw(CurrentUser student, UUID homeworkId) {
    Homework task = access.visible(student, homeworkId);
    task.withdraw();
    return task;
  }
}
