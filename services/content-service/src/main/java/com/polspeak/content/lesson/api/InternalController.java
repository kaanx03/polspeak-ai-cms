package com.polspeak.content.lesson.api;

import com.polspeak.content.api.InternalApi;
import com.polspeak.content.api.model.CefrLevelDto;
import com.polspeak.content.api.model.LessonDuplicateDto;
import com.polspeak.content.api.model.LessonExcerptDto;
import com.polspeak.content.api.model.LessonStatusDto;
import com.polspeak.content.api.model.LessonSummaryDto;
import com.polspeak.content.api.model.RelatedLessonsRequestDto;
import com.polspeak.content.api.model.TopicCategoryDto;
import com.polspeak.content.api.model.TopicContextDto;
import com.polspeak.content.curriculum.application.GetTopicUseCase;
import com.polspeak.content.lesson.application.GetLessonSummaryUseCase;
import com.polspeak.content.lesson.application.LessonSnapshot;
import com.polspeak.content.lesson.domain.module.LessonText;
import com.polspeak.content.search.application.FindRelatedLessonsUseCase;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/** Answers other services. The gateway does not pass these addresses on. */
@RestController
@PreAuthorize("hasRole('SERVICE')")
class InternalController implements InternalApi {

  private static final int MOST_SIMILAR = 20;
  private static final int LONGEST_EXCERPT = 3000;

  private final GetLessonSummaryUseCase getSummary;
  private final GetTopicUseCase getTopic;
  private final FindRelatedLessonsUseCase findRelated;

  InternalController(
      GetLessonSummaryUseCase getSummary,
      GetTopicUseCase getTopic,
      FindRelatedLessonsUseCase findRelated) {
    this.getSummary = getSummary;
    this.getTopic = getTopic;
    this.findRelated = findRelated;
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

  @Override
  public ResponseEntity<List<LessonExcerptDto>> findSimilarLessons(
      RelatedLessonsRequestDto request) {
    return ResponseEntity.ok(
        findRelated.similar(request.getOwnerId(), request.getText(), MOST_SIMILAR).stream()
            .map(found ->
                new LessonExcerptDto(
                    found.lesson().id(),
                    CefrLevelDto.valueOf(found.lesson().level().name()),
                    found.lesson().title(),
                    excerpt(found.lesson()),
                    found.score()))
            .toList());
  }

  @Override
  public ResponseEntity<List<LessonDuplicateDto>> findDuplicateLessons(
      RelatedLessonsRequestDto request) {
    return ResponseEntity.ok(
        findRelated.duplicates(request.getOwnerId(), request.getText()).stream()
            .limit(MOST_SIMILAR)
            .map(found ->
                new LessonDuplicateDto(found.lesson().id(), found.lesson().title(), found.score()))
            .toList());
  }

  /** The beginning of the text of a lesson, up to a whole sentence of the lesson. */
  private static String excerpt(LessonSnapshot lesson) {
    var excerpt = new StringBuilder();
    for (String sentence : LessonText.sentences(lesson.modules())) {
      if (excerpt.length() + sentence.length() >= LONGEST_EXCERPT) {
        break;
      }
      excerpt.append(excerpt.isEmpty() ? "" : "\n").append(sentence);
    }
    return excerpt.toString();
  }
}
