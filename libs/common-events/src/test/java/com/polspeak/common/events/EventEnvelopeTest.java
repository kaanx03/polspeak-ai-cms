package com.polspeak.common.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

class EventEnvelopeTest {

  private final JsonMapper json = JsonMapper.builder().build();

  @Test
  void usesTheDocumentedFieldNamesAndSurvivesARoundTrip() {
    var event =
        new EventEnvelope<>(
            UUID.randomUUID(),
            "homework.graded",
            1,
            Instant.parse("2027-01-15T18:20:00Z"),
            "classroom-service",
            UUID.randomUUID(),
            Map.of("grade", "5"));

    String text = json.writeValueAsString(event);

    assertThat(json.readTree(text).propertyNames())
        .containsExactlyInAnyOrder(
            "event_id", "type", "version", "occurred_at", "producer", "owner_id", "payload");
    assertThat(json.readTree(text).get("occurred_at").asString()).isEqualTo("2027-01-15T18:20:00Z");
    assertThat(json.readValue(text, new TypeReference<EventEnvelope<Map<String, String>>>() {}))
        .isEqualTo(event);
  }
}
