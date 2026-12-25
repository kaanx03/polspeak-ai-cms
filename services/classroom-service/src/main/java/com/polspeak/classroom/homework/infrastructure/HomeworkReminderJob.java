package com.polspeak.classroom.homework.infrastructure;

import com.polspeak.classroom.homework.application.PublishDueSoonRemindersUseCase;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Runs the reminders; the lock lets only one copy of the service do it. */
@Component
class HomeworkReminderJob {

  private final PublishDueSoonRemindersUseCase reminders;

  HomeworkReminderJob(PublishDueSoonRemindersUseCase reminders) {
    this.reminders = reminders;
  }

  @Scheduled(cron = "${polspeak.homework.reminder-cron:0 0 * * * *}")
  @SchedulerLock(name = "homework-due-soon", lockAtLeastFor = "1m")
  void run() {
    reminders.publish();
  }
}
