package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.generation.application.LinkDraftUseCase;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
class DraftCreatedHandler implements EventHandler {

  private final LinkDraftUseCase link;

  DraftCreatedHandler(LinkDraftUseCase link) {
    this.link = link;
  }

  @Override
  public Set<String> types() {
    return Set.of("lesson.draft-created");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    JsonNode payload = event.payload();
    JsonNode job = payload.get("job_id");
    if (job != null && !job.isNull()) {
      link.link(
          UUID.fromString(job.asString()),
          UUID.fromString(payload.get("owner_id").asString()),
          UUID.fromString(payload.get("lesson_id").asString()));
    }
  }
}
