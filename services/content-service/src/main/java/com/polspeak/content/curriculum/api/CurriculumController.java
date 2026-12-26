package com.polspeak.content.curriculum.api;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.content.api.CurriculumApi;
import com.polspeak.content.api.model.CefrLevelDto;
import com.polspeak.content.api.model.CoveredTopicsDto;
import com.polspeak.content.api.model.NewTopicDto;
import com.polspeak.content.api.model.TopicCategoryDto;
import com.polspeak.content.api.model.TopicDto;
import com.polspeak.content.api.model.TopicSuggestionDto;
import com.polspeak.content.api.model.TopicUpdateDto;
import com.polspeak.content.curriculum.application.CreateTopicUseCase;
import com.polspeak.content.curriculum.application.DeleteTopicUseCase;
import com.polspeak.content.curriculum.application.GetTopicUseCase;
import com.polspeak.content.curriculum.application.ListTopicsUseCase;
import com.polspeak.content.curriculum.application.SuggestTopicsUseCase;
import com.polspeak.content.curriculum.application.TopicDraft;
import com.polspeak.content.curriculum.application.TopicSnapshot;
import com.polspeak.content.curriculum.application.UpdateTopicUseCase;
import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.curriculum.domain.TopicCategory;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/** The curriculum of the signed-in teacher. */
@RestController
@PreAuthorize("hasRole('TEACHER')")
class CurriculumController implements CurriculumApi {

  private final ListTopicsUseCase listTopics;
  private final GetTopicUseCase getTopic;
  private final CreateTopicUseCase createTopic;
  private final UpdateTopicUseCase updateTopic;
  private final DeleteTopicUseCase deleteTopic;
  private final SuggestTopicsUseCase suggestTopics;

  CurriculumController(
      ListTopicsUseCase listTopics,
      GetTopicUseCase getTopic,
      CreateTopicUseCase createTopic,
      UpdateTopicUseCase updateTopic,
      DeleteTopicUseCase deleteTopic,
      SuggestTopicsUseCase suggestTopics) {
    this.listTopics = listTopics;
    this.getTopic = getTopic;
    this.createTopic = createTopic;
    this.updateTopic = updateTopic;
    this.deleteTopic = deleteTopic;
    this.suggestTopics = suggestTopics;
  }

  @Override
  public ResponseEntity<List<TopicDto>> listTopics(@Nullable CefrLevelDto level) {
    return ResponseEntity.ok(
        listTopics.list(CurrentUser.get().id(), level(level)).stream()
            .map(CurriculumController::toDto)
            .toList());
  }

  @Override
  public ResponseEntity<TopicDto> getTopic(UUID id) {
    return ResponseEntity.ok(toDto(getTopic.get(CurrentUser.get().id(), id)));
  }

  @Override
  public ResponseEntity<TopicDto> createTopic(NewTopicDto request) {
    var draft =
        new TopicDraft(
            level(request.getLevel()),
            category(request.getCategory()),
            request.getTitle(),
            request.getDescription(),
            request.getPosition(),
            request.getPrerequisiteIds());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(toDto(createTopic.create(CurrentUser.get().id(), draft)));
  }

  @Override
  public ResponseEntity<TopicDto> updateTopic(UUID id, TopicUpdateDto request) {
    var draft =
        new TopicDraft(
            level(request.getLevel()),
            category(request.getCategory()),
            request.getTitle(),
            request.getDescription(),
            request.getPosition(),
            request.getPrerequisiteIds());
    return ResponseEntity.ok(toDto(updateTopic.update(CurrentUser.get().id(), id, draft)));
  }

  @Override
  public ResponseEntity<Void> deleteTopic(UUID id) {
    deleteTopic.delete(CurrentUser.get().id(), id);
    return ResponseEntity.noContent().build();
  }

  @Override
  public ResponseEntity<TopicSuggestionDto> suggestNextTopic(CoveredTopicsDto request) {
    var suggestion = new TopicSuggestionDto();
    suggestTopics
        .next(CurrentUser.get().id(), request.getCoveredTopicIds())
        .map(CurriculumController::toDto)
        .ifPresent(suggestion::setTopic);
    return ResponseEntity.ok(suggestion);
  }

  @Override
  public ResponseEntity<List<TopicDto>> listTopicsWithoutLesson() {
    return ResponseEntity.ok(
        suggestTopics.withoutLesson(CurrentUser.get().id()).stream()
            .map(CurriculumController::toDto)
            .toList());
  }

  private static @Nullable CefrLevel level(@Nullable CefrLevelDto level) {
    return level == null ? null : CefrLevel.valueOf(level.name());
  }

  private static @Nullable TopicCategory category(@Nullable TopicCategoryDto category) {
    return category == null ? null : TopicCategory.valueOf(category.name());
  }

  private static TopicDto toDto(TopicSnapshot topic) {
    return new TopicDto(
        topic.id(),
        CefrLevelDto.valueOf(topic.level().name()),
        TopicCategoryDto.valueOf(topic.category().name()),
        topic.title(),
        topic.description(),
        topic.position(),
        topic.prerequisites(),
        topic.createdAt(),
        topic.updatedAt());
  }
}
