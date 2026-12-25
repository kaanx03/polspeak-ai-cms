package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.api.model.NewHomeworkDto;
import com.polspeak.classroom.homework.domain.Homework;
import com.polspeak.classroom.homework.domain.HomeworkRepository;
import com.polspeak.classroom.homework.domain.HomeworkType;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.web.ProblemException;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateHomeworkUseCase {

  private final HomeworkRepository homework;
  private final StudentRepository students;
  private final HomeworkAnnouncements announcements;
  private final Clock clock;

  CreateHomeworkUseCase(
      HomeworkRepository homework,
      StudentRepository students,
      HomeworkAnnouncements announcements,
      Clock clock) {
    this.homework = homework;
    this.students = students;
    this.announcements = announcements;
    this.clock = clock;
  }

  @Transactional
  public Homework create(UUID ownerId, NewHomeworkDto sent) {
    if (students.findByIdAndOwnerId(sent.getStudentId(), ownerId).isEmpty()) {
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "This student does not exist.");
    }
    UUID lesson = sent.getLessonContentId().orElse(null);
    HomeworkType type =
        sent.getType() != null
            ? HomeworkType.valueOf(sent.getType().name())
            : lesson != null ? HomeworkType.LESSON : HomeworkType.FILE;
    var task =
        new Homework(
            UUID.randomUUID(),
            ownerId,
            sent.getStudentId(),
            sent.getTitle(),
            type,
            clock.instant());
    task.changeDescription(sent.getDescription().orElse(null));
    task.changeLessonContent(lesson);
    task.changeDueDate(sent.getDueDate().orElse(null));
    if (sent.getTeacherFiles() != null) {
      task.replaceTeacherFiles(Attachments.files(sent.getTeacherFiles()));
    }
    if (sent.getTeacherLinks() != null) {
      task.replaceTeacherLinks(Attachments.links(sent.getTeacherLinks()));
    }
    homework.save(task);
    announcements.publish("homework.assigned", task);
    return task;
  }
}
