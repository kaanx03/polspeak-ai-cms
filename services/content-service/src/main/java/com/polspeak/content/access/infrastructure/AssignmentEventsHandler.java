package com.polspeak.content.access.infrastructure;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.content.access.application.GrantAccessUseCase;
import com.polspeak.content.access.application.RevokeAccessUseCase;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Gives and takes away access when lessons are assigned and unassigned. */
@Component
class AssignmentEventsHandler implements EventHandler {

  private final GrantAccessUseCase grantAccess;
  private final RevokeAccessUseCase revokeAccess;

  AssignmentEventsHandler(GrantAccessUseCase grantAccess, RevokeAccessUseCase revokeAccess) {
    this.grantAccess = grantAccess;
    this.revokeAccess = revokeAccess;
  }

  @Override
  public Set<String> types() {
    return Set.of("lesson.assigned", "lesson.unassigned");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    JsonNode payload = event.payload();
    var learnerId = EventFields.id(payload, "learner_id");
    var lessonId = EventFields.id(payload, "lesson_id");
    if ("lesson.assigned".equals(event.type())) {
      grantAccess.grant(learnerId, lessonId, EventFields.optionalId(payload, "learner_user_id"));
    } else {
      revokeAccess.revoke(learnerId, lessonId);
    }
  }
}
