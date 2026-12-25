package com.polspeak.common.events;

import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Reacts to events. One copy of the service handles each event, once. An exception repeats the
 * attempt, and after several attempts the event moves to the dead-letter topic.
 */
public interface EventHandler {

  /** The event types this handler wants. */
  Set<String> types();

  void handle(EventEnvelope<JsonNode> event);

  /**
   * Whether the handler and the note "already handled" share one transaction. A slow handler
   * answers {@code false} and has to cope with a repeated event by itself.
   */
  default boolean inTransaction() {
    return true;
  }
}
