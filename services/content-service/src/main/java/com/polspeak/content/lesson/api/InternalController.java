package com.polspeak.content.lesson.api;

import com.polspeak.content.api.InternalApi;
import com.polspeak.content.api.model.CefrLevelDto;
import com.polspeak.content.api.model.LessonStatusDto;
import com.polspeak.content.api.model.LessonSummaryDto;
import com.polspeak.content.api.model.TopicCategoryDto;
import com.polspeak.content.api.model.TopicContextDto;
import com.polspeak.content.curriculum.application.GetTopicUseCase;
import com.polspeak.content.lesson.application.GetLessonSummaryUseCase;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/** Answers other services. The gateway does not pass these addresses on. */
@RestController
@PreAuthorize("hasRole('SERVICE')")
class InternalController implements InternalApi {

  private final GetLessonSummaryUseCase getSummary;
  private final GetTopicUseCase getTopic;

  InternalController(GetLessonSummaryUseCase getSummary, GetTopicUseCase getTopic) {
    this.getSummary = getSummary;
    this.getTopic = getTopic;
  }

  @Override
  public ResponseEntity<LessonSummaryDto> getLessonSummary(UUID id, UUID ownerId) {
    var lesson = getSummary.get(ownerId, id);
    return ResponseEntity.ok(
        new LessonSummaryDto(
            lesson.id(),
            lesson.ownerId(),
            CefrLevelDto.valueOf(lesson.level().name()),
            lesson.title(),
            LessonStatusDto.valueOf(lesson.status().name())));
  }

  @Override
  public ResponseEntity<TopicContextDto> getTopicContext(UUID id, UUID ownerId) {
    var topic = getTopic.get(ownerId, id);
    return ResponseEntity.ok(
        new TopicContextDto(
            topic.id(),
            topic.ownerId(),
            CefrLevelDto.valueOf(topic.level().name()),
            TopicCategoryDto.valueOf(topic.category().name()),
            topic.title(),
            topic.description()));
  }
}
