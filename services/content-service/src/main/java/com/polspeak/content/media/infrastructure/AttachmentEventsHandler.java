package com.polspeak.content.media.infrastructure;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.content.media.application.RemoveAttachmentsUseCase;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Deletes attachments together with what they were attached to. */
@Component
class AttachmentEventsHandler implements EventHandler {

  private final RemoveAttachmentsUseCase attachments;

  AttachmentEventsHandler(RemoveAttachmentsUseCase attachments) {
    this.attachments = attachments;
  }

  @Override
  public Set<String> types() {
    return Set.of("learner.deleted", "homework.deleted", "conversation.cleared");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    JsonNode payload = event.payload();
    var learnerId = UUID.fromString(payload.path("learner_id").asString(""));
    if ("learner.deleted".equals(event.type())) {
      attachments.removeAll(learnerId);
    } else {
      attachments.remove(
          learnerId,
          payload
              .path("file_ids")
              .valueStream()
              .map(id -> UUID.fromString(id.asString()))
              .toList());
    }
  }
}
