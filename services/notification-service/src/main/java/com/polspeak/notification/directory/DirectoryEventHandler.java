package com.polspeak.notification.directory;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.notification.events.Payload;
import com.polspeak.notification.message.MessageService;
import com.polspeak.notification.notification.NotificationService;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** Keeps the copy of who belongs to whom. The events of one student arrive in order. */
@Component
public class DirectoryEventHandler implements EventHandler {

  private final PersonRepository people;
  private final MessageService messages;
  private final NotificationService notifications;

  DirectoryEventHandler(
      PersonRepository people, MessageService messages, NotificationService notifications) {
    this.people = people;
    this.messages = messages;
    this.notifications = notifications;
  }

  @Override
  public Set<String> types() {
    return Set.of(
        "learner.created", "learner.updated", "learner.account-linked", "learner.deleted");
  }

  @Override
  @Transactional
  public void handle(EventEnvelope<JsonNode> event) {
    Payload data = Payload.of(event);
    UUID learnerId = data.id("learner_id");
    if (event.type().equals("learner.deleted")) {
      messages.deleteConversation(learnerId);
      notifications.deleteOfStudent(learnerId, data.optionalId("user_id"));
      people.findById(learnerId).ifPresent(people::delete);
    } else {
      people.save(
          new Person(
              learnerId,
              data.optionalId("user_id"),
              data.id("owner_id"),
              data.text("display_name")));
    }
  }
}
