package com.polspeak.content.search.infrastructure;

import com.polspeak.common.events.BroadcastEventHandler;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.content.search.application.LessonIndex;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Every copy of the service hears about every changed lesson and updates its own index. */
@Component
class IndexUpdates implements BroadcastEventHandler {

  private final LessonIndex index;

  IndexUpdates(LessonIndex index) {
    this.index = index;
  }

  @Override
  public Set<String> types() {
    return Set.of(
        "lesson.created",
        "lesson.draft-created",
        "lesson.updated",
        "lesson.published",
        "lesson.archived",
        "lesson.deleted");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    index.refresh(UUID.fromString(event.payload().get("lesson_id").asString()));
  }
}
