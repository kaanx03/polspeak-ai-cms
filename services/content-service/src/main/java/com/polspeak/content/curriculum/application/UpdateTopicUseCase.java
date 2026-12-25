package com.polspeak.content.curriculum.application;

import com.polspeak.common.web.ProblemException;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Changes a topic. */
@Service
public class UpdateTopicUseCase {

  private final CurriculumTopicRepository topics;
  private final ApplicationEventPublisher changes;
  private final Clock clock;

  UpdateTopicUseCase(
      CurriculumTopicRepository topics, ApplicationEventPublisher changes, Clock clock) {
    this.topics = topics;
    this.changes = changes;
    this.clock = clock;
  }

  @Transactional
  public TopicSnapshot update(UUID ownerId, UUID id, TopicDraft draft) {
    var topic =
        topics
            .findByIdAndOwnerId(id, ownerId)
            .orElseThrow(
                () -> new ProblemException(HttpStatus.NOT_FOUND, "The topic was not found."));
    topic.change(
        Objects.requireNonNullElse(draft.level(), topic.level()),
        Objects.requireNonNullElse(draft.category(), topic.category()),
        Objects.requireNonNullElse(draft.title(), topic.title()),
        Objects.requireNonNullElse(draft.description(), topic.description()),
        Objects.requireNonNullElse(draft.position(), topic.position()),
        clock.instant().truncatedTo(ChronoUnit.MICROS));
    changes.publishEvent(new TopicsChanged(ownerId));
    return TopicSnapshot.of(topic);
  }
}
