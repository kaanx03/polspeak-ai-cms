package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.application.TopicCatalog;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Adds the topic title when a lesson is read, so that a renamed topic does not leave old titles in
 * cached lessons.
 */
@Component
public class TopicTitles {

  private final TopicCatalog catalog;

  TopicTitles(TopicCatalog catalog) {
    this.catalog = catalog;
  }

  /** The title of a topic of the teacher, unless it was deleted. */
  Optional<String> find(UUID ownerId, UUID topicId) {
    return catalog.ofOwner(ownerId).titleOf(topicId);
  }

  public LessonDetails describe(LessonSnapshot lesson) {
    var topicId = lesson.topicId();
    return new LessonDetails(
        lesson, topicId == null ? null : find(lesson.ownerId(), topicId).orElse(null));
  }
}
