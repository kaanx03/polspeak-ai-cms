package com.polspeak.common.events;

import java.util.Set;
import tools.jackson.databind.JsonNode;

/**
 * Receives new events in every copy of the service, for state that each copy keeps in memory. An
 * event can arrive more than once, and events from before the start are not delivered.
 */
public interface BroadcastEventHandler {

  Set<String> types();

  void handle(EventEnvelope<JsonNode> event);
}
