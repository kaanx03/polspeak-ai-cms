package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

class GeneratedDraftTest extends AbstractApiTest {

  private final UUID owner = UUID.randomUUID();

  @Autowired private List<EventHandler> handlers;
  @Autowired private TransactionTemplate transaction;

  private void complete(UUID job, Object modules) {
    Map<String, Object> payload =
        Map.of(
            "job_id",
            job,
            "owner_id",
            owner,
            "topic_id",
            UUID.randomUUID(),
            "level",
            "B1",
            "title",
            "Generated",
            "description",
            "",
            "modules",
            modules);
    var event =
        new EventEnvelope<JsonNode>(
            UUID.randomUUID(),
            "generation.completed",
            1,
            Instant.now(),
            "test",
            owner,
            json.valueToTree(payload));
    transaction.executeWithoutResult(_ ->
        handlers.stream()
            .filter(h -> h.types().contains(event.type()))
            .forEach(h -> h.handle(event)));
  }

  private JsonNode list() {
    return body(send(HttpMethod.GET, "/api/v1/lessons", teacher(owner), null));
  }

  @Test
  void aJobBecomesOneDraftHoweverOftenItIsReported() {
    var job = UUID.randomUUID();
    complete(job, List.of(section("a")));
    complete(job, List.of(section("a")));

    assertThat(list().get("total").asInt()).isEqualTo(1);
    var lesson = list().get("items").get(0);
    assertThat(lesson.get("origin").asString()).isEqualTo("AI");
    assertThat(lesson.get("status").asString()).isEqualTo("DRAFT");
    assertThat(events.typesFor(UUID.fromString(lesson.get("id").asString())))
        .containsExactly("lesson.draft-created");
  }

  @Test
  void contentThatBreaksARuleIsDroppedWithoutFailing() {
    var twoCorrect =
        Map.of(
            "id",
            "q",
            "type",
            "quiz",
            "options",
            List.of(
                Map.of("id", "a", "text", "x", "correct", true),
                Map.of("id", "b", "text", "y", "correct", true)));
    complete(UUID.randomUUID(), List.of(twoCorrect));
    complete(UUID.randomUUID(), List.of(Map.of("id", "a", "type", "unknown")));
    complete(UUID.randomUUID(), List.of(section("x".repeat(65))));

    assertThat(list().get("total").asInt()).isZero();
  }
}
