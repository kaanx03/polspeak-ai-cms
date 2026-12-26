package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

class StudentAccessTest extends AbstractApiTest {

  private final UUID owner = UUID.randomUUID();
  private final UUID learner = UUID.randomUUID();
  private final UUID account = UUID.randomUUID();

  @Autowired private List<EventHandler> handlers;
  @Autowired private TransactionTemplate transaction;

  private void receive(String type, Map<String, Object> payload) {
    var event =
        new EventEnvelope<JsonNode>(
            UUID.randomUUID(), type, 1, Instant.now(), "test", owner, json.valueToTree(payload));
    transaction.executeWithoutResult(
        _ -> handlers.stream().filter(h -> h.types().contains(type)).forEach(h -> h.handle(event)));
  }

  private Map<String, Object> learnerPayload(UUID userId) {
    var payload = new HashMap<String, Object>();
    payload.put("learner_id", learner);
    payload.put("owner_id", owner);
    payload.put("user_id", userId);
    return payload;
  }

  private Map<String, Object> assignment(JsonNode lesson) {
    return Map.of(
        "learner_id", learner, "lesson_id", lesson.get("id").asString(), "owner_id", owner);
  }

  private int statusOfReading(JsonNode lesson) {
    return send(
            HttpMethod.GET,
            "/api/v1/lessons/" + lesson.get("id").asString(),
            student(account),
            null)
        .getResponse()
        .getStatus();
  }

  @Test
  void aStudentReadsOnlyPublishedAssignedLessons() {
    var lesson = createLesson(teacher(owner), section("a"));
    receive("learner.created", learnerPayload(null));
    receive("lesson.assigned", assignment(lesson));
    receive("learner.account-linked", learnerPayload(account));
    assertThat(statusOfReading(lesson)).as("still a draft").isEqualTo(404);

    var published = body(publish(teacher(owner), lesson));
    assertThat(statusOfReading(lesson)).isEqualTo(200);

    send(
        HttpMethod.POST,
        "/api/v1/lessons/" + lesson.get("id").asString() + "/unpublish",
        teacher(owner),
        Map.of("version", published.get("version").asInt()));
    assertThat(statusOfReading(lesson)).as("back to draft").isEqualTo(404);
  }

  @Test
  void accessEndsWithTheAssignmentOrTheLearner() {
    var lesson = createLesson(teacher(owner), section("a"));
    publish(teacher(owner), lesson);
    assertThat(statusOfReading(lesson)).as("not assigned").isEqualTo(404);

    receive("learner.created", learnerPayload(account));
    receive("lesson.assigned", assignment(lesson));
    assertThat(statusOfReading(lesson)).isEqualTo(200);

    receive("lesson.unassigned", assignment(lesson));
    assertThat(statusOfReading(lesson)).isEqualTo(404);

    receive("lesson.assigned", assignment(lesson));
    receive("learner.deleted", learnerPayload(account));
    assertThat(statusOfReading(lesson)).isEqualTo(404);
  }

  @Test
  void anArchivedLessonHasToBeGivenAgain() {
    var lesson = createLesson(teacher(owner), section("a"));
    var state = body(publish(teacher(owner), lesson));
    receive("learner.created", learnerPayload(account));
    receive("lesson.assigned", assignment(lesson));

    for (var step : List.of("archive", "restore", "publish")) {
      var result =
          send(
              HttpMethod.POST,
              "/api/v1/lessons/" + lesson.get("id").asString() + "/" + step,
              teacher(owner),
              Map.of("version", state.get("version").asInt()));
      assertThat(result).hasStatus(200);
      state = body(result);
      assertThat(statusOfReading(lesson)).as(step).isEqualTo(404);
    }
    receive("lesson.assigned", assignment(lesson));
    assertThat(statusOfReading(lesson)).isEqualTo(200);
  }

  @Test
  void studentsCannotListOrChangeLessons() {
    assertThat(send(HttpMethod.GET, "/api/v1/lessons", student(account), null)).hasStatus(403);
    assertThat(
            send(
                HttpMethod.POST,
                "/api/v1/lessons",
                student(account),
                Map.of("level", "A1", "title", "x")))
        .hasStatus(403);
  }
}
