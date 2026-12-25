package com.polspeak.classroom.homework.application;

import com.polspeak.classroom.homework.domain.HomeworkRepository;
import com.polspeak.classroom.homework.domain.HomeworkStatus;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reminds once of each homework that is not handed in and due the next day. */
@Service
public class PublishDueSoonRemindersUseCase {

  private final HomeworkRepository homework;
  private final HomeworkAnnouncements announcements;
  private final Clock clock;

  PublishDueSoonRemindersUseCase(
      HomeworkRepository homework, HomeworkAnnouncements announcements, Clock clock) {
    this.homework = homework;
    this.announcements = announcements;
    this.clock = clock;
  }

  @Transactional
  public void publish() {
    LocalDate tomorrow = LocalDate.now(clock).plusDays(1);
    homework
        .findByStatusAndDueDateAndReminderSentAtIsNull(HomeworkStatus.PENDING, tomorrow)
        .forEach(
            task -> {
              announcements.publish("homework.due-soon", task);
              task.markReminderSent(clock.instant());
            });
  }
}
