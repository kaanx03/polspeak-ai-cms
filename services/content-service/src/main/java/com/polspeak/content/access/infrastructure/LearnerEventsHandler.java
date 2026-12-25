package com.polspeak.content.access.infrastructure;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.content.access.application.RemoveLearnerUseCase;
import com.polspeak.content.access.application.SaveLearnerUseCase;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Keeps the copy of the learners up to date. */
@Component
class LearnerEventsHandler implements EventHandler {

  private final SaveLearnerUseCase saveLearner;
  private final RemoveLearnerUseCase removeLearner;

  LearnerEventsHandler(SaveLearnerUseCase saveLearner, RemoveLearnerUseCase removeLearner) {
    this.saveLearner = saveLearner;
    this.removeLearner = removeLearner;
  }

  @Override
  public Set<String> types() {
    return Set.of(
        "learner.created", "learner.updated", "learner.account-linked", "learner.deleted");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    JsonNode payload = event.payload();
    var learnerId = EventFields.id(payload, "learner_id");
    if ("learner.deleted".equals(event.type())) {
      removeLearner.remove(learnerId);
    } else {
      saveLearner.save(
          learnerId,
          EventFields.id(payload, "owner_id"),
          EventFields.optionalId(payload, "user_id"));
    }
  }
}
