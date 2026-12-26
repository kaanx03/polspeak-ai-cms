package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.application.TopicCatalog;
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

  public LessonDetails describe(LessonSnapshot lesson) {
    var topicId = lesson.topicId();
    return new LessonDetails(
        lesson,
        topicId == null ? null : catalog.ofOwner(lesson.ownerId()).titleOf(topicId).orElse(null));
  }
}
