package com.polspeak.classroom.assignment.infrastructure;

import com.polspeak.classroom.ServiceClients;
import com.polspeak.classroom.assignment.domain.LessonContent;
import com.polspeak.classroom.client.content.InternalApi;
import com.polspeak.classroom.client.content.model.LessonStatusDto;
import com.polspeak.classroom.client.content.model.LessonSummaryDto;
import com.polspeak.common.web.ServiceCalls;
import com.polspeak.common.web.ServiceUnavailableException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
class ContentServiceLessonContent implements LessonContent {

  private final ServiceCalls calls;

  ContentServiceLessonContent(ServiceCalls calls) {
    this.calls = calls;
  }

  @Override
  public Optional<Summary> find(UUID lessonId, UUID ownerId) {
    try {
      LessonSummaryDto lesson =
          calls.callRepeatably(
              "content-service",
              client ->
                  Objects.requireNonNull(
                      ServiceClients.of(client, "content-service", InternalApi.class)
                          .getLessonSummary(lessonId, ownerId)
                          .getBody()));
      return Optional.of(
          new Summary(
              lesson.getId(),
              lesson.getOwnerId(),
              lesson.getTitle(),
              lesson.getStatus() == LessonStatusDto.PUBLISHED));
    } catch (HttpClientErrorException.NotFound e) {
      return Optional.empty();
    } catch (ServiceUnavailableException e) {
      throw new UnavailableException(e);
    }
  }
}
