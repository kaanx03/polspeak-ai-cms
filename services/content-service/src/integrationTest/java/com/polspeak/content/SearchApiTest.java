package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.common.events.BroadcastEventHandler;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.content.search.application.LessonIndex;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

class SearchApiTest extends AbstractApiTest {

  private static final String STORY =
      "Last summer we travelled along the coast. We slept in a tent, cooked on a small fire and"
          + " swam every morning before breakfast.";

  private final UUID owner = UUID.randomUUID();
  private final String token = teacher(owner);

  @Autowired private LessonIndex index;
  @Autowired private BroadcastEventHandler updates;

  @Test
  void findsLessonsByAnyFormOfAWord() {
    var story = lesson(token, "A summer story", STORY);
    lesson(token, "Food", "We eat soup.");
    var ofAnother = lesson(teacher(UUID.randomUUID()), "Travelling", STORY);
    index.synchronise();

    assertThat(titles("travels")).containsExactly("A summer story");
    assertThat(titles("the")).isEmpty();
    assertThat(titles("grammar")).isEmpty();
    assertThat(story.get("id")).isNotEqualTo(ofAnother.get("id"));
  }

  @Test
  void followsTheEventsOfALesson() {
    var lesson = lesson(token, "Volcanoes", "Lava is hot.");
    assertThat(events.typesFor(UUID.fromString(lesson.get("id").asString())))
        .contains("lesson.created");
    announce("lesson.created", lesson);
    assertThat(titles("volcano")).containsExactly("Volcanoes");

    String path = "/api/v1/lessons/" + lesson.get("id").asString();
    send(HttpMethod.PATCH, path, token, Map.of("version", 0, "title", "Glaciers"));
    announce("lesson.updated", lesson);
    assertThat(titles("volcano")).isEmpty();
    assertThat(titles("glacier")).containsExactly("Glaciers");

    assertThat(send(HttpMethod.DELETE, path, token, null)).hasStatus(204);
    assertThat(titles("glacier")).as("deleted, but still in the index").isEmpty();
    announce("lesson.deleted", lesson);
    assertThat(index.search(owner, "glacier", 10)).isEmpty();
  }

  @Test
  void anArchivedLessonIsNotFound() {
    var lesson = lesson(token, "Deserts", "Sand is dry.");
    index.synchronise();
    String path = "/api/v1/lessons/" + lesson.get("id").asString();

    assertThat(send(HttpMethod.POST, path + "/archive", token, Map.of("version", 0)))
        .hasStatus(200);
    announce("lesson.archived", lesson);
    assertThat(index.search(owner, "desert", 10)).isEmpty();
    assertThat(index.synchronise()).as("nothing left to do").isZero();

    assertThat(send(HttpMethod.POST, path + "/restore", token, Map.of("version", 1)))
        .hasStatus(200);
    announce("lesson.updated", lesson);
    assertThat(titles("desert")).containsExactly("Deserts");
  }

  @Test
  void aComparisonFindsWhatNoEventTold() {
    var lesson = lesson(token, "Planets", "Mars is red.");
    index.synchronise();
    assertThat(titles("mars")).hasSize(1);
    assertThat(index.synchronise()).as("nothing changed").isZero();

    send(HttpMethod.DELETE, "/api/v1/lessons/" + lesson.get("id").asString(), token, null);

    assertThat(index.synchronise()).isEqualTo(1);
    assertThat(index.search(owner, "mars", 10)).isEmpty();
  }

  @Test
  void tellsOtherServicesAboutSimilarLessonsAndDuplicates() {
    lesson(token, "A summer story", STORY);
    index.synchronise();
    String service = "SERVICE." + UUID.randomUUID();

    var similar = body(related("similar", service, "A lesson about travelling in summer")).get(0);
    assertThat(similar.get("title").asString()).isEqualTo("A summer story");
    assertThat(similar.get("excerpt").asString()).isEqualTo(STORY);
    assertThat(similar.get("score").asDouble()).isPositive();

    var duplicate =
        body(related("duplicates", service, STORY.replace("a small fire", "a big fire"))).get(0);
    assertThat(duplicate.get("similarity").asDouble()).isBetween(0.6, 0.99);
    assertThat(body(related("duplicates", service, "Something else in five words"))).isEmpty();
  }

  @Test
  void onlyTeachersSearchAndOnlyServicesAskForRelatedLessons() {
    assertThat(send(HttpMethod.GET, "/api/v1/search?q=a", student(owner), null)).hasStatus(403);
    assertThat(send(HttpMethod.GET, "/api/v1/search?q=a", null, null)).hasStatus(401);
    assertThat(send(HttpMethod.GET, "/api/v1/search", token, null)).hasStatus(400);
    assertThat(related("similar", token, "a")).hasStatus(403);
    assertThat(related("duplicates", token, "a")).hasStatus(403);
  }

  private MvcTestResult related(String kind, String caller, String text) {
    return send(
        HttpMethod.POST,
        "/internal/lessons/" + kind,
        caller,
        Map.of("owner_id", owner, "text", text));
  }

  private List<String> titles(String query) {
    var result = send(HttpMethod.GET, "/api/v1/search?q=" + query, token, null);
    assertThat(result).hasStatusOk();
    return body(result).valueStream().map(l -> l.get("title").asString()).toList();
  }

  private JsonNode lesson(String teacher, String title, String text) {
    var result =
        send(
            HttpMethod.POST,
            "/api/v1/lessons",
            teacher,
            Map.of(
                "level",
                "B1",
                "title",
                title,
                "modules",
                List.of(Map.of("id", "1", "type", "text", "text", text))));
    assertThat(result).hasStatus(201);
    return body(result);
  }

  private void announce(String type, JsonNode lesson) {
    JsonNode payload = json.valueToTree(Map.of("lesson_id", lesson.get("id").asString()));
    updates.handle(
        new EventEnvelope<>(
            UUID.randomUUID(), type, 1, Instant.now(), "content-service", owner, payload));
  }
}
