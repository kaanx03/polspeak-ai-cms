package com.polspeak.classroom.assignment.infrastructure;

import com.polspeak.classroom.ServiceAddresses;
import com.polspeak.classroom.assignment.domain.LessonContent;
import com.polspeak.common.web.ServiceTokens;
import java.net.http.HttpClient;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@Component
class ContentServiceLessonContent implements LessonContent {

  private final RestClient client;
  private final ServiceTokens tokens;

  ContentServiceLessonContent(
      RestClient.Builder builder, ServiceTokens tokens, ServiceAddresses addresses) {
    var factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().connectTimeout(addresses.connectTimeout()).build());
    factory.setReadTimeout(addresses.readTimeout());
    this.client = builder.baseUrl(addresses.contentUrl()).requestFactory(factory).build();
    this.tokens = tokens;
  }

  @JsonNaming(SnakeCaseStrategy.class)
  private record Response(UUID id, UUID ownerId, String title, String status) {}

  @Override
  public Optional<Summary> find(UUID lessonId, UUID ownerId) {
    String authorization = authorization();
    try {
      Response response =
          client
              .get()
              .uri("/internal/lessons/{id}/summary?owner_id={owner}", lessonId, ownerId)
              .header(HttpHeaders.AUTHORIZATION, authorization)
              .retrieve()
              .body(Response.class);
      return Optional.ofNullable(response)
          .map(
              r -> new Summary(r.id(), r.ownerId(), r.title(), "PUBLISHED".equals(r.status())));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (RuntimeException e) {
      throw new UnavailableException(e);
    }
  }

  /** Kept apart, so that a failure here is not taken for an answer to the request itself. */
  private String authorization() {
    try {
      return tokens.bearer();
    } catch (RuntimeException e) {
      throw new UnavailableException(e);
    }
  }
}
