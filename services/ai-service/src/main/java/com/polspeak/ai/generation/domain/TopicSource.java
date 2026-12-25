package com.polspeak.ai.generation.domain;

import java.util.Optional;
import java.util.UUID;

/** Where topics come from. */
public interface TopicSource {

  /**
   * Looks up a topic of this teacher.
   *
   * @throws TopicSourceUnavailableException if the topic cannot be asked for now
   */
  Optional<Topic> find(UUID topicId, UUID ownerId);
}
