package com.polspeak.content.curriculum.application;

import com.polspeak.common.web.ProblemException;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Deletes a topic. Its lessons are kept. */
@Service
public class DeleteTopicUseCase {

  private final CurriculumTopicRepository topics;
  private final TopicLessons lessons;
  private final ApplicationEventPublisher changes;

  DeleteTopicUseCase(
      CurriculumTopicRepository topics, TopicLessons lessons, ApplicationEventPublisher changes) {
    this.topics = topics;
    this.lessons = lessons;
    this.changes = changes;
  }

  @Transactional
  public void delete(UUID ownerId, UUID id) {
    var topic =
        topics
            .findByIdAndOwnerId(id, ownerId)
            .orElseThrow(
                () -> new ProblemException(HttpStatus.NOT_FOUND, "The topic was not found."));
    lessons.unlink(id);
    topics.delete(topic);
    changes.publishEvent(new TopicsChanged(ownerId));
  }
}
