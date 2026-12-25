package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.api.model.SubmissionDto;
import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.common.web.CurrentUser;
import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubmitHomeworkUseCase {

  private final HomeworkAccess access;
  private final HomeworkAnnouncements announcements;
  private final Clock clock;

  SubmitHomeworkUseCase(
      HomeworkAccess access, HomeworkAnnouncements announcements, Clock clock) {
    this.access = access;
    this.announcements = announcements;
    this.clock = clock;
  }

  @Transactional
  public Homework submit(CurrentUser student, UUID homeworkId, SubmissionDto sent) {
    Homework task = access.visible(student, homeworkId);
    task.submit(
        Attachments.files(sent.getFiles()), sent.getNote().orElse(null), clock.instant());
    announcements.publish("homework.submitted", task);
    return task;
  }
}
