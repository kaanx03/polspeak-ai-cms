package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.application.TopicLessons;
import com.polspeak.content.lesson.domain.LessonRepository;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/** Takes the lessons off a topic that is being deleted, in the transaction of the deletion. */
@Service
class UnlinkTopicLessons implements TopicLessons {

  private final LessonRepository lessons;
  private final ApplicationEventPublisher changes;

  UnlinkTopicLessons(LessonRepository lessons, ApplicationEventPublisher changes) {
    this.lessons = lessons;
    this.changes = changes;
  }

  @Override
  public Set<UUID> topicsWithLesson(UUID ownerId) {
    return lessons.topicsWithLesson(ownerId);
  }

  @Override
  public void unlink(UUID topicId) {
    var affected = lessons.idsOfTopic(topicId);
    lessons.unlinkTopic(topicId);
    affected.forEach(id -> changes.publishEvent(new LessonChanged(id)));
  }
}
