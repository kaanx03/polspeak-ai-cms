package com.polspeak.content.curriculum.application;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.curriculum.domain.CurriculumTopic;
import com.polspeak.content.curriculum.domain.TopicCategory;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** The state of a topic at one moment, safe to hand out and to cache. */
public record TopicSnapshot(
    UUID id,
    UUID ownerId,
    CefrLevel level,
    TopicCategory category,
    String title,
    String description,
    int position,
    Set<UUID> prerequisites,
    Instant createdAt,
    Instant updatedAt) {

  public static TopicSnapshot of(CurriculumTopic topic) {
    return new TopicSnapshot(
        topic.id(),
        topic.ownerId(),
        topic.level(),
        topic.category(),
        topic.title(),
        topic.description(),
        topic.position(),
        topic.prerequisites(),
        topic.createdAt(),
        topic.updatedAt());
  }
}
