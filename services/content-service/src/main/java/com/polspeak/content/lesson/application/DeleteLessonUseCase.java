package com.polspeak.content.lesson.application;

import com.polspeak.common.events.EventPublisher;
import com.polspeak.content.access.domain.LessonAccessRepository;
import com.polspeak.content.lesson.domain.LessonRepository;
import com.polspeak.content.lesson.events.LessonDeletedEvent;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deletes a lesson and the access to it. */
@Service
public class DeleteLessonUseCase {

  private final LessonRepository lessons;
  private final LessonAccessRepository access;
  private final EventPublisher events;
  private final ApplicationEventPublisher changes;

  DeleteLessonUseCase(
      LessonRepository lessons,
      LessonAccessRepository access,
      EventPublisher events,
      ApplicationEventPublisher changes) {
    this.lessons = lessons;
    this.access = access;
    this.events = events;
    this.changes = changes;
  }

  @Transactional
  public void delete(UUID ownerId, UUID id) {
    var lesson = lessons.findByIdAndOwnerId(id, ownerId).orElseThrow(LessonProblems::notFound);
    lessons.delete(lesson);
    access.removeLesson(id);
    events.publish("lesson.deleted", id, ownerId, new LessonDeletedEvent(id, ownerId));
    changes.publishEvent(new LessonChanged(id));
  }
}
