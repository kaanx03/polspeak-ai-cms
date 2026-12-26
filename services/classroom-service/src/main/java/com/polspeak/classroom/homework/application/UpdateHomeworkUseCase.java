package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.api.model.HomeworkUpdateDto;
import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.classroom.homework.domain.HomeworkType;
import com.polspeak.common.web.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateHomeworkUseCase {

  private final HomeworkAccess access;

  UpdateHomeworkUseCase(HomeworkAccess access) {
    this.access = access;
  }

  @Transactional
  public Homework update(CurrentUser teacher, UUID homeworkId, HomeworkUpdateDto sent) {
    Homework task = access.visible(teacher, homeworkId);
    if (sent.getTitle() != null) {
      task.retitle(sent.getTitle());
    }
    if (sent.getType() != null) {
      task.changeType(HomeworkType.valueOf(sent.getType().name()));
    }
    sent.getDescription().ifPresent(task::changeDescription);
    sent.getLessonContentId().ifPresent(task::changeLessonContent);
    sent.getDueDate().ifPresent(task::changeDueDate);
    if (sent.getTeacherFiles() != null) {
      task.replaceTeacherFiles(Attachments.files(sent.getTeacherFiles()));
    }
    if (sent.getTeacherLinks() != null) {
      task.replaceTeacherLinks(Attachments.links(sent.getTeacherLinks()));
    }
    return task;
  }
}
