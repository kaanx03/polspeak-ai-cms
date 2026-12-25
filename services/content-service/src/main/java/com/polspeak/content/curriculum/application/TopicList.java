package com.polspeak.content.curriculum.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** All topics of one owner, ordered by level and position. */
public record TopicList(List<TopicSnapshot> topics) {

  public Optional<String> titleOf(UUID topicId) {
    return topics.stream()
        .filter(t -> t.id().equals(topicId))
        .map(TopicSnapshot::title)
        .findFirst();
  }
}
