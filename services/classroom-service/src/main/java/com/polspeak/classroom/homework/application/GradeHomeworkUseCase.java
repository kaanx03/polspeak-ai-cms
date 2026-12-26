package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.common.web.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradeHomeworkUseCase {

  private final HomeworkAccess access;
  private final HomeworkAnnouncements announcements;

  GradeHomeworkUseCase(HomeworkAccess access, HomeworkAnnouncements announcements) {
    this.access = access;
    this.announcements = announcements;
  }

  @Transactional
  public Homework grade(CurrentUser teacher, UUID homeworkId, String grade) {
    Homework task = access.visible(teacher, homeworkId);
    task.grade(grade);
    announcements.publish("homework.graded", task);
    return task;
  }
}
