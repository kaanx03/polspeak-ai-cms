package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.generation.domain.Topic;
import com.polspeak.ai.generation.domain.TopicSource;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Asks content-service for a topic. */
@Component
class HttpTopicSource implements TopicSource {

  private final ContentCalls content;

  HttpTopicSource(ContentCalls content) {
    this.content = content;
  }

  @Override
  public Optional<Topic> find(UUID topicId, UUID ownerId) {
    return content
        .ask(api -> api.getTopicContext(topicId, ownerId))
        .map(t -> new Topic(t.getTitle(), t.getCategory().name(), t.getDescription()));
  }
}
