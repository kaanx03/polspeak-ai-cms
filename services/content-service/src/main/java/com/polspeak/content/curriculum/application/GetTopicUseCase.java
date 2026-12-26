package com.polspeak.content.curriculum.application;

import com.polspeak.common.web.ProblemException;
import com.polspeak.content.curriculum.domain.CurriculumTopicRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Reads one topic of an owner. */
@Service
public class GetTopicUseCase {

  private final CurriculumTopicRepository topics;

  GetTopicUseCase(CurriculumTopicRepository topics) {
    this.topics = topics;
  }

  public TopicSnapshot get(UUID ownerId, UUID id) {
    return topics
        .findByIdAndOwnerId(id, ownerId)
        .map(TopicSnapshot::of)
        .orElseThrow(() -> new ProblemException(HttpStatus.NOT_FOUND, "The topic was not found."));
  }
}
