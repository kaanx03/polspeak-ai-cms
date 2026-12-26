package com.polspeak.classroom.assignment.infrastructure;

import com.polspeak.classroom.assignment.domain.LessonContent;
import com.polspeak.common.web.ServiceCalls;
import com.polspeak.common.web.ServiceUnavailableException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@Component
class ContentServiceLessonContent implements LessonContent {

  private static final String ADDRESS =
      "http://content-service/internal/lessons/{id}/summary?owner_id={owner}";

  private final ServiceCalls calls;

  ContentServiceLessonContent(ServiceCalls calls) {
    this.calls = calls;
  }

  @JsonNaming(SnakeCaseStrategy.class)
  private record Response(UUID id, UUID ownerId, String title, String status) {}

  @Override
  public Optional<Summary> find(UUID lessonId, UUID ownerId) {
    try {
      Response lesson =
          calls.call(
              "content-service",
              client ->
                  client
                      .get()
                      .uri(ADDRESS, lessonId, ownerId)
                      .retrieve()
                      .requiredBody(Response.class));
      return Optional.of(
          new Summary(
              lesson.id(), lesson.ownerId(), lesson.title(), "PUBLISHED".equals(lesson.status())));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (ServiceUnavailableException e) {
      throw new UnavailableException(e);
    }
  }
}
