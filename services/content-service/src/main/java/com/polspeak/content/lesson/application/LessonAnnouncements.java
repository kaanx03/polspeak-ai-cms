package com.polspeak.content.lesson.application;

import com.polspeak.common.events.EventPublisher;
import com.polspeak.content.lesson.domain.Lesson;
import com.polspeak.content.lesson.events.LessonEvent;
import org.springframework.stereotype.Component;

/** Sends the events that describe a lesson as it is now. */
@Component
class LessonAnnouncements {

  private final EventPublisher events;

  LessonAnnouncements(EventPublisher events) {
    this.events = events;
  }

  void created(Lesson lesson) {
    send("lesson.created", lesson);
  }

  void published(Lesson lesson) {
    send("lesson.published", lesson);
  }

  void updated(Lesson lesson) {
    send("lesson.updated", lesson);
  }

  void archived(Lesson lesson) {
    send("lesson.archived", lesson);
  }

  private void send(String type, Lesson lesson) {
    events.publish(
        type,
        lesson.id(),
        lesson.ownerId(),
        new LessonEvent(
            lesson.id(),
            lesson.ownerId(),
            lesson.title(),
            lesson.level().name(),
            lesson.status().name()));
  }
}
