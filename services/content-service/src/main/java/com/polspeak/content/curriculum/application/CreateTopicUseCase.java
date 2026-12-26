package com.polspeak.content.curriculum.application;

import com.polspeak.content.curriculum.domain.CurriculumTopic;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Adds a topic to the curriculum of a teacher. */
@Service
public class CreateTopicUseCase {

  private final CurriculumTopicRepository topics;
  private final Prerequisites prerequisites;
  private final ApplicationEventPublisher changes;
  private final Clock clock;

  CreateTopicUseCase(
      CurriculumTopicRepository topics,
      Prerequisites prerequisites,
      ApplicationEventPublisher changes,
      Clock clock) {
    this.topics = topics;
    this.prerequisites = prerequisites;
    this.changes = changes;
    this.clock = clock;
  }

  @Transactional
  public TopicSnapshot create(UUID ownerId, TopicDraft draft) {
    var level = Objects.requireNonNull(draft.level());
    Integer position = draft.position();
    String description = draft.description();
    var topic =
        CurriculumTopic.create(
            ownerId,
            level,
            Objects.requireNonNull(draft.category()),
            Objects.requireNonNull(draft.title()),
            description == null ? "" : description,
            position == null ? topics.lastPosition(ownerId, level) + 1 : position,
            clock.instant().truncatedTo(ChronoUnit.MICROS));
    Set<UUID> before = Objects.requireNonNullElse(draft.prerequisites(), Set.of());
    prerequisites.requireKnown(ownerId, before);
    topic.require(before); // nothing needs a new topic yet, so there is no circle
    topics.save(topic);
    changes.publishEvent(new TopicsChanged(ownerId));
    return TopicSnapshot.of(topic);
  }
}
