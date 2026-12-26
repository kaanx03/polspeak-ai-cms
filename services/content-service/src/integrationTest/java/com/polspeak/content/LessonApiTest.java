package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.content.lesson.domain.LessonRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

class LessonApiTest extends AbstractApiTest {

  private static final String LESSONS = "/api/v1/lessons";

  private final String owner = teacher(UUID.randomUUID());

  @Autowired private LessonRepository lessons;

  private static String path(JsonNode lesson) {
    return LESSONS + "/" + lesson.get("id").asString();
  }

  @Test
  void modulesThatAreNotSentStayAndNullRemovesThem() {
    var lesson = createLesson(owner, section("a"));

    var kept =
        send(HttpMethod.PATCH, path(lesson), owner, Map.of("version", 0, "title", "Same modules"));
    assertThat(body(kept).get("modules")).hasSize(1);

    var change = json.createObjectNode().put("version", body(kept).get("version").asInt());
    change.putNull("modules");
    assertThat(body(send(HttpMethod.PATCH, path(lesson), owner, change)).get("modules")).isEmpty();
  }

  @Test
  void aLessonIsCreatedReadChangedPublishedAndDeleted() {
    var lesson = createLesson(owner, section("a"));
    assertThat(lesson.get("status").asString()).isEqualTo("DRAFT");
    assertThat(lesson.get("origin").asString()).isEqualTo("MANUAL");
    assertThat(lesson.get("modules").get(0).get("type").asString()).isEqualTo("section");

    var changed =
        send(
            HttpMethod.PATCH,
            path(lesson),
            owner,
            Map.of("version", lesson.get("version").asInt(), "title", "Better"));
    assertThat(changed).hasStatus(200);
    assertThat(body(changed).get("modules")).hasSize(1);
    assertThat(body(send(HttpMethod.GET, path(lesson), owner, null)).get("title").asString())
        .isEqualTo("Better");

    var published = publish(owner, body(changed));
    assertThat(published).hasStatus(200);
    assertThat(body(published).get("status").asString()).isEqualTo("PUBLISHED");

    assertThat(send(HttpMethod.DELETE, path(lesson), owner, null)).hasStatus(204);
    assertThat(send(HttpMethod.GET, path(lesson), owner, null)).hasStatus(404);
    assertThat(events.typesFor(UUID.fromString(lesson.get("id").asString())))
        .containsExactly("lesson.created", "lesson.updated", "lesson.published", "lesson.deleted");
  }

  @Test
  void anOutdatedVersionIsRefused() {
    var lesson = createLesson(owner, section("a"));
    var edit = Map.of("version", lesson.get("version").asInt(), "title", "First");
    assertThat(send(HttpMethod.PATCH, path(lesson), owner, edit)).hasStatus(200);

    assertThat(send(HttpMethod.PATCH, path(lesson), owner, edit)).hasStatus(409);
    assertThat(publish(owner, lesson)).hasStatus(409);
  }

  @Test
  void twoCopiesOfALessonCannotBothBeSaved() {
    UUID id = UUID.fromString(createLesson(owner, section("a")).get("id").asString());
    var first = lessons.findById(id).orElseThrow();
    var second = lessons.findById(id).orElseThrow();
    first.publish(Instant.now());
    lessons.save(first);
    second.publish(Instant.now());

    Assertions.assertThatThrownBy(() -> lessons.save(second))
        .isInstanceOf(ObjectOptimisticLockingFailureException.class);
  }

  @Test
  void brokenContentNamesTheModule() {
    var result =
        send(
            HttpMethod.POST,
            LESSONS,
            owner,
            Map.of(
                "level",
                "B1",
                "title",
                "Gaps",
                "modules",
                List.of(
                    section("a"),
                    Map.of(
                        "id",
                        "g",
                        "type",
                        "fill_in_blank",
                        "text",
                        "I {{1}}.",
                        "blanks",
                        List.of(Map.of("id", "1"))))));

    assertThat(result).hasStatus(422);
    assertThat(body(result).get("detail").asString()).startsWith("Module 2 (fill_in_blank): ");
    var error = body(result).get("errors").get(0);
    assertThat(error.get("position").asInt()).isEqualTo(2);
    assertThat(error.get("module_id").asString()).isEqualTo("g");
    assertThat(error.get("field").asString()).isEqualTo("blanks[0].answer");
  }

  @Test
  void requestsThatCannotBeReadOrBreakLimitsGet400() {
    assertThat(
            send(
                HttpMethod.POST,
                LESSONS,
                owner,
                Map.of("level", "B1", "title", "x", "modules", List.of(Map.of("type", "nope")))))
        .hasStatus(400);
    assertThat(send(HttpMethod.GET, LESSONS + "?size=1000", owner, null)).hasStatus(400);
    assertThat(send(HttpMethod.PUT, LESSONS + "/order", owner, List.of())).hasStatus(400);
  }

  @Test
  void anotherTeacherSeesNothing() {
    var lesson = createLesson(owner, section("a"));
    String other = teacher(UUID.randomUUID());

    assertThat(send(HttpMethod.GET, path(lesson), owner, null)).hasStatus(200);
    assertThat(send(HttpMethod.GET, path(lesson), other, null)).hasStatus(404);
    assertThat(send(HttpMethod.DELETE, path(lesson), other, null)).hasStatus(404);
    assertThat(publish(other, lesson)).hasStatus(404);
    assertThat(body(send(HttpMethod.GET, LESSONS, other, null)).get("total").asInt()).isZero();
  }

  @Test
  void reorderingKeepsTheVersionsAndIsAllOrNothing() {
    var first = createLesson(owner, section("a"));
    var second = createLesson(owner, section("a"));
    send(HttpMethod.GET, path(first), owner, null);
    var swap =
        List.of(
            Map.of("id", first.get("id").asString(), "position", 5),
            Map.of("id", second.get("id").asString(), "position", 2));

    assertThat(send(HttpMethod.PUT, LESSONS + "/order", owner, swap)).hasStatus(204);

    var list = body(send(HttpMethod.GET, LESSONS + "?level=B1", owner, null)).get("items");
    assertThat(list.get(0).get("id")).isEqualTo(second.get("id"));
    assertThat(list.get(1).get("version")).isEqualTo(first.get("version"));
    assertThat(body(send(HttpMethod.GET, path(first), owner, null)).get("position").asInt())
        .isEqualTo(5);

    var broken =
        List.of(
            Map.of("id", first.get("id").asString(), "position", 9),
            Map.of("id", UUID.randomUUID().toString(), "position", 1));
    assertThat(send(HttpMethod.PUT, LESSONS + "/order", owner, broken)).hasStatus(404);
    assertThat(body(send(HttpMethod.GET, path(first), owner, null)).get("position").asInt())
        .isEqualTo(5);
  }

  private MvcTestResult act(String action, JsonNode lesson) {
    return send(
        HttpMethod.POST,
        path(lesson) + "/" + action,
        owner,
        Map.of("version", lesson.get("version").asInt()));
  }

  @Test
  void anArchivedLessonLeavesTheListAndComesBackAsADraft() {
    var published = body(publish(owner, createLesson(owner, section("a"))));

    var archived = act("archive", published);
    assertThat(archived).hasStatus(200);
    assertThat(body(archived).get("status").asString()).isEqualTo("ARCHIVED");
    assertThat(body(send(HttpMethod.GET, LESSONS, owner, null)).get("total").asInt()).isZero();
    assertThat(
            body(send(HttpMethod.GET, LESSONS + "?status=ARCHIVED", owner, null))
                .get("total")
                .asInt())
        .isEqualTo(1);
    assertThat(act("archive", body(archived))).hasStatus(409);
    assertThat(act("publish", body(archived))).hasStatus(409);

    var restored = act("restore", body(archived));
    assertThat(restored).hasStatus(200);
    assertThat(body(restored).get("status").asString()).isEqualTo("DRAFT");
    assertThat(act("restore", body(restored))).hasStatus(409);
    assertThat(events.typesFor(UUID.fromString(published.get("id").asString())))
        .containsExactly("lesson.created", "lesson.published", "lesson.archived", "lesson.updated");
  }
}
