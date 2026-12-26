package com.polspeak.content.lesson.infrastructure;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.content.api.model.NewLessonDto;
import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.application.ModuleMapper;
import com.polspeak.content.lesson.application.SaveGeneratedDraftUseCase;
import com.polspeak.content.lesson.domain.LessonContent;
import com.polspeak.content.lesson.domain.LessonContentException;
import jakarta.validation.Validator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Saves the result of a generation job. Content that breaks a rule will break it on every attempt,
 * so it is logged and dropped.
 */
@Component
class GenerationCompletedHandler implements EventHandler {

  private static final Logger LOG = LoggerFactory.getLogger(GenerationCompletedHandler.class);

  private final SaveGeneratedDraftUseCase saveDraft;
  private final ModuleMapper modules;
  private final JsonMapper json;
  private final Validator validator;

  GenerationCompletedHandler(
      SaveGeneratedDraftUseCase saveDraft,
      ModuleMapper modules,
      JsonMapper json,
      Validator validator) {
    this.saveDraft = saveDraft;
    this.modules = modules;
    this.json = json;
    this.validator = validator;
  }

  @Override
  public Set<String> types() {
    return Set.of("generation.completed");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    JsonNode payload = event.payload();
    try {
      UUID jobId = UUID.fromString(payload.path("job_id").asString(""));
      UUID ownerId = UUID.fromString(payload.path("owner_id").asString(""));
      // The payload has the fields of a new lesson, so the limits of the API apply to it too.
      NewLessonDto lesson = json.treeToValue(payload, NewLessonDto.class);
      var violations = validator.validate(lesson);
      if (!violations.isEmpty()) {
        var first = violations.iterator().next();
        drop(event, first.getPropertyPath() + " " + first.getMessage());
        return;
      }
      String description = lesson.getDescription();
      saveDraft.save(
          ownerId,
          jobId,
          new LessonContent(
              CefrLevel.valueOf(lesson.getLevel().name()),
              lesson.getTitle(),
              description == null ? "" : description,
              lesson.getTopicId().orElse(null),
              modules.toDomain(Objects.requireNonNullElse(lesson.getModules(), List.of()))));
    } catch (LessonContentException | IllegalArgumentException | JacksonException e) {
      drop(event, e.getMessage());
    }
  }

  private static void drop(EventEnvelope<JsonNode> event, String reason) {
    LOG.warn("No draft is saved for event {}: {}", event.eventId(), reason);
  }
}
