package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.client.content.InternalApi;
import com.polspeak.ai.client.content.model.TopicContextDto;
import com.polspeak.ai.generation.domain.Topic;
import com.polspeak.ai.generation.domain.TopicSource;
import com.polspeak.ai.generation.domain.TopicSourceUnavailableException;
import com.polspeak.common.web.ServiceCalls;
import com.polspeak.common.web.ServiceUnavailableException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/** Asks content-service for a topic, with the client generated from its API description. */
@Component
class HttpTopicSource implements TopicSource {

  private final ServiceCalls calls;

  HttpTopicSource(ServiceCalls calls) {
    this.calls = calls;
  }

  @Override
  public Optional<Topic> find(UUID topicId, UUID ownerId) {
    try {
      TopicContextDto topic =
          calls.call(
              "content-service",
              client -> {
                var named = client.mutate().baseUrl("http://content-service").build();
                var api =
                    HttpServiceProxyFactory.builderFor(RestClientAdapter.create(named))
                        .build()
                        .createClient(InternalApi.class);
                return Objects.requireNonNull(api.getTopicContext(topicId, ownerId).getBody());
              });
      return Optional.of(
          new Topic(topic.getTitle(), topic.getCategory().name(), topic.getDescription()));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (HttpClientErrorException | ServiceUnavailableException e) {
      throw new TopicSourceUnavailableException(e);
    }
  }
}
