package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.generation.domain.Topic;
import com.polspeak.ai.generation.domain.TopicSource;
import com.polspeak.ai.generation.domain.TopicSourceUnavailableException;
import com.polspeak.common.web.ServiceTokens;
import java.net.http.HttpClient;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Asks content-service for a topic. */
@Component
class HttpTopicSource implements TopicSource {

  private final RestClient client;
  private final ServiceTokens tokens;

  HttpTopicSource(
      RestClient.Builder builder,
      ServiceTokens tokens,
      AiProperties properties,
      @Value("${polspeak.services.content-url:http://localhost:8082}") String contentUrl) {
    var http =
        HttpClient.newBuilder()
            .connectTimeout(properties.topics().connectTimeout())
            .version(HttpClient.Version.HTTP_1_1)
            .build();
    var requests = new JdkClientHttpRequestFactory(http);
    requests.setReadTimeout(properties.topics().readTimeout());
    this.client = builder.baseUrl(contentUrl).requestFactory(requests).build();
    this.tokens = tokens;
  }

  @Override
  public Optional<Topic> find(UUID topicId, UUID ownerId) {
    try {
      Topic topic =
          client
              .get()
              .uri("/internal/topics/{id}?owner_id={owner}", topicId, ownerId)
              .headers(h -> h.set(HttpHeaders.AUTHORIZATION, tokens.bearer()))
              .retrieve()
              .body(Topic.class);
      return Optional.of(Objects.requireNonNull(topic));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (RestClientException e) {
      throw new TopicSourceUnavailableException(e);
    }
  }
}
