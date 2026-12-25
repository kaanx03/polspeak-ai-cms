package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.LessonHistoryRepository;
import com.polspeak.classroom.schedule.domain.ScheduledLesson;
import com.polspeak.classroom.schedule.domain.ScheduledLessonRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteScheduledLessonUseCase {

  private final LessonLookup lookup;
  private final ScheduledLessonRepository lessons;
  private final LessonHistoryRepository history;
  private final LessonAnnouncements announcements;

  DeleteScheduledLessonUseCase(
      LessonLookup lookup,
      ScheduledLessonRepository lessons,
      LessonHistoryRepository history,
      LessonAnnouncements announcements) {
    this.lookup = lookup;
    this.lessons = lessons;
    this.history = history;
    this.announcements = announcements;
  }

  @Transactional
  public void delete(UUID ownerId, UUID lessonId) {
    ScheduledLesson lesson = lookup.changeable(ownerId, lessonId);
    history.deleteAll(history.findByOwnerIdAndLessonId(ownerId, lessonId));
    announcements.publish("schedule.lesson-cancelled", ownerId, lesson);
    lessons.delete(lesson);
  }
}
