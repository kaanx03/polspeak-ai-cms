package com.polspeak.content.access.infrastructure;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

/** Reads ids from an event. A missing required id fails, and the event goes to the dead letters. */
final class EventFields {

  private EventFields() {}

  static UUID id(JsonNode payload, String field) {
    return UUID.fromString(payload.path(field).asString(""));
  }

  static @Nullable UUID optionalId(JsonNode payload, String field) {
    var value = payload.path(field);
    return value.isString() ? UUID.fromString(value.asString()) : null;
  }
}
