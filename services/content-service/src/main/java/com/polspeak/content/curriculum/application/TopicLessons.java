package com.polspeak.content.curriculum.application;

import java.util.Set;
import java.util.UUID;

/** What the curriculum needs from the lessons. */
public interface TopicLessons {

  /** Removes the link from all lessons of the topic; the lessons stay. */
  void unlink(UUID topicId);

  /** The topics that have at least one lesson in use. */
  Set<UUID> topicsWithLesson(UUID ownerId);
}
