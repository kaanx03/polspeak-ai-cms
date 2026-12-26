package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.application.SaveGeneratedDraftUseCase;
import com.polspeak.content.lesson.domain.LessonContent;
import com.polspeak.content.lesson.domain.module.TextModule;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

class VersionApiTest extends AbstractApiTest {

  private final UUID ownerId = UUID.randomUUID();
  private final String owner = teacher(ownerId);

  @Autowired private SaveGeneratedDraftUseCase saveDraft;

  private static Map<String, Object> text(String id, String text) {
    return Map.of("id", id, "type", "text", "text", text);
  }

  private JsonNode change(JsonNode lesson, Map<String, Object> change) {
    var all = new HashMap<>(change);
    all.put("version", lesson.get("version").asInt());
    var result = send(HttpMethod.PATCH, path(lesson), owner, all);
    assertThat(result.getResponse().getStatus()).isEqualTo(200);
    return body(result);
  }

  private static String path(JsonNode lesson) {
    return "/api/v1/lessons/" + lesson.get("id").asString();
  }

  private JsonNode versions(JsonNode lesson) {
    return body(send(HttpMethod.GET, path(lesson) + "/versions", owner, null));
  }

  private JsonNode compare(JsonNode lesson, int from, int to) {
    return body(
        send(
            HttpMethod.GET,
            path(lesson) + "/versions/comparison?from=" + from + "&to=" + to,
            owner,
            null));
  }

  @Test
  void everyChangeOfTheContentIsAVersion() {
    var lesson = createLesson(owner, text("a", "Tom has went to the shop yesterday"));
    var changed =
        change(
            lesson,
            Map.of(
                "title",
                "A better lesson",
                "modules",
                List.of(text("a", "Tom went to the old shop yesterday"), section("b"))));
    var same = change(changed, Map.of("title", "A better lesson"));
    publish(owner, same);

    assertThat(versions(lesson).valueStream().map(v -> v.get("number").asInt()))
        .containsExactly(2, 1);
    assertThat(versions(lesson).get(0).get("ai_draft").asBoolean()).isFalse();

    var comparison = compare(lesson, 1, 2);
    assertThat(comparison.get("fields").get(0).get("field").asString()).isEqualTo("TITLE");
    assertThat(comparison.get("blocks").valueStream().map(b -> b.get("change").asString()))
        .containsExactly("CHANGED", "ADDED");
    assertThat(
            comparison
                .get("blocks")
                .get(0)
                .get("text")
                .valueStream()
                .filter(r -> !r.get("change").asString().equals("KEPT"))
                .map(r -> r.get("change").asString() + " " + r.get("text").asString().strip()))
        .containsExactly("REMOVED has", "ADDED old");
    assertThat(comparison.has("ai_draft_kept")).isFalse();
    assertThat(compare(lesson, 2, 2).get("blocks")).isEmpty();
  }

  @Test
  void showsHowMuchOfTheAiDraftWasKept() {
    saveDraft.save(
        ownerId,
        UUID.randomUUID(),
        new LessonContent(
            CefrLevel.B1,
            "Generated",
            "",
            null,
            List.of(new TextModule("a", "one two three four", null))));
    var lesson = body(send(HttpMethod.GET, "/api/v1/lessons", owner, null)).get("items").get(0);
    change(lesson, Map.of("modules", List.of(text("a", "one two three five six"))));

    assertThat(versions(lesson).get(1).get("ai_draft").asBoolean()).isTrue();
    assertThat(compare(lesson, 1, 2).get("ai_draft_kept").asDouble()).isEqualTo(0.75);
  }

  @Test
  void versionsBelongToTheTeacherOfTheLesson() {
    var lesson = createLesson(owner, section("a"));
    var other = teacher(UUID.randomUUID());

    for (var path : List.of("/versions", "/versions/comparison?from=1&to=1")) {
      assertThat(status(path(lesson) + path, other)).isEqualTo(404);
      assertThat(status(path(lesson) + path, student(UUID.randomUUID()))).isEqualTo(403);
    }
    assertThat(status(path(lesson) + "/versions/comparison?from=1&to=9", owner)).isEqualTo(404);
  }

  private int status(String path, String token) {
    return send(HttpMethod.GET, path, token, null).getResponse().getStatus();
  }
}
