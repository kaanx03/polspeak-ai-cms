package com.polspeak.classroom.assignment.infrastructure;

import com.polspeak.classroom.assignment.application.MarkLessonUnavailableUseCase;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** An archived or deleted lesson can no longer be opened. */
@Component
class LessonWithdrawnHandler implements EventHandler {

  private final MarkLessonUnavailableUseCase markUnavailable;

  LessonWithdrawnHandler(MarkLessonUnavailableUseCase markUnavailable) {
    this.markUnavailable = markUnavailable;
  }

  @Override
  public Set<String> types() {
    return Set.of("lesson.archived", "lesson.deleted");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    markUnavailable.mark(
        UUID.fromString(event.payload().get("owner_id").asString()),
        UUID.fromString(event.payload().get("lesson_id").asString()));
  }
}
