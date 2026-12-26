package com.polspeak.notification.events;

import com.polspeak.common.events.EventEnvelope;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

/** Reads the fields of an event. A missing required field makes the event fail. */
public record Payload(JsonNode fields) {

  public static Payload of(EventEnvelope<JsonNode> event) {
    return new Payload(event.payload());
  }

  public String text(String name) {
    String value = optionalText(name);
    if (value == null) {
      throw new IllegalArgumentException("The event has no " + name);
    }
    return value;
  }

  public @Nullable String optionalText(String name) {
    JsonNode value = fields.get(name);
    return value == null || value.isNull() ? null : value.asString();
  }

  public UUID id(String name) {
    return UUID.fromString(text(name));
  }

  public @Nullable UUID optionalId(String name) {
    String value = optionalText(name);
    return value == null ? null : UUID.fromString(value);
  }

  public boolean flag(String name) {
    JsonNode value = fields.get(name);
    return value != null && value.asBoolean();
  }

  public List<UUID> ids(String name) {
    JsonNode values = fields.get(name);
    if (values == null || !values.isArray()) {
      throw new IllegalArgumentException("The event has no list " + name);
    }
    var ids = new ArrayList<UUID>();
    for (JsonNode value : values) {
      ids.add(UUID.fromString(value.asString()));
    }
    return ids;
  }
}
