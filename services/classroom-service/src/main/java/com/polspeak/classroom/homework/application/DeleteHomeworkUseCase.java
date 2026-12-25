package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.classroom.homework.domain.HomeworkRepository;
import com.polspeak.classroom.homework.events.HomeworkDeletedPayload;
import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteHomeworkUseCase {

  private final HomeworkAccess access;
  private final HomeworkRepository homework;
  private final EventPublisher events;

  DeleteHomeworkUseCase(
      HomeworkAccess access, HomeworkRepository homework, EventPublisher events) {
    this.access = access;
    this.homework = homework;
    this.events = events;
  }

  @Transactional
  public void delete(CurrentUser teacher, UUID homeworkId) {
    Homework task = access.visible(teacher, homeworkId);
    homework.delete(task);
    events.publish(
        "homework.deleted",
        task.getStudentId(),
        task.getOwnerId(),
        new HomeworkDeletedPayload(homeworkId, task.getStudentId(), task.getOwnerId()));
  }
}
