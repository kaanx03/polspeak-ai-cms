package com.polspeak.user.account;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Deletes the login of a student whose profile was deleted. */
@Component
class LearnerDeletedHandler implements EventHandler {

  private final UserService users;

  LearnerDeletedHandler(UserService users) {
    this.users = users;
  }

  @Override
  public Set<String> types() {
    return Set.of("learner.deleted");
  }

  @Override
  public void handle(EventEnvelope<JsonNode> event) {
    users.deleteLearnerAccount(UUID.fromString(event.payload().required("learner_id").asString()));
  }
}
