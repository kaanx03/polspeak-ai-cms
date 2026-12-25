package com.polspeak.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

class EditorApiTest extends AbstractApiTest {

  private static final Map<String, Object> QUIZ =
      Map.of(
          "id", "quiz-7",
          "type", "quiz",
          "question", "Where is the cat?",
          "image_url", "/media/cat.png",
          "options",
              List.of(
                  Map.of("id", "a", "text", "Here", "correct", true),
                  Map.of("id", "b", "text", "There", "correct", false)));

  private final String teacher = teacher();

  @Test
  void writesAnExerciseFromAText() {
    var request =
        Map.of(
            "action", "FROM_TEXT",
            "level", "B1",
            "module_type", "fill_in_blank",
            "source_text", "Maria learns to cook.");

    MvcTestResult result = send(HttpMethod.POST, "/api/v1/ai/blocks", teacher, request);

    assertThat(result).hasStatus(200);
    JsonNode module = body(result).get("module");
    assertThat(module.get("type").asString()).isEqualTo("fill_in_blank");
    assertThat(module.get("blanks").size()).isPositive();
  }

  @Test
  void anEasierQuizKeepsItsIdAndPicture() {
    var request = Map.of("action", "EASIER", "level", "B1", "module", QUIZ);

    JsonNode module =
        body(send(HttpMethod.POST, "/api/v1/ai/rewrite", teacher, request)).get("module");

    assertThat(module.get("id").asString()).isEqualTo("quiz-7");
    assertThat(module.get("image_url").asString()).isEqualTo("/media/cat.png");
    assertThat(module.has("audio_url")).isFalse();
  }

  @Test
  void anOutputThatFailsTheChecksIsNotOffered() {
    var request =
        Map.of(
            "action", "FROM_TEXT",
            "level", "B1",
            "module_type", "quiz",
            "source_text", "[fake:always-broken]");

    assertThat(send(HttpMethod.POST, "/api/v1/ai/blocks", teacher, request)).hasStatus(422);
  }

  @Test
  void estimatesTheLevelOfATextOrOfModules() {
    MvcTestResult text =
        send(
            HttpMethod.POST,
            "/api/v1/ai/level-estimate",
            teacher,
            Map.of("text", "Anna lives in a small house. She has a dog."));
    assertThat(text).hasStatus(200);
    assertThat(body(text).get("score").asDouble()).isBetween(0.0, 3.0);

    MvcTestResult modules =
        send(
            HttpMethod.POST,
            "/api/v1/ai/level-estimate",
            teacher,
            Map.of("modules", List.of(QUIZ)));
    assertThat(modules).hasStatus(200);

    assertThat(send(HttpMethod.POST, "/api/v1/ai/level-estimate", teacher, Map.of()))
        .hasStatus(422);
  }

  @Test
  void onlyTeachersUseTheEditorActions() {
    var request = Map.of("text", "A cat.");
    String student = "STUDENT:" + UUID.randomUUID();

    assertThat(send(HttpMethod.POST, "/api/v1/ai/level-estimate", student, request)).hasStatus(403);
    assertThat(send(HttpMethod.GET, "/api/v1/ai/usage", student, null)).hasStatus(403);
  }

  @Test
  void aCallIsTakenFromTheDailyBudget() {
    JsonNode before = body(send(HttpMethod.GET, "/api/v1/ai/usage", teacher, null));
    assertThat(before.get("capacity").asLong()).isEqualTo(100_000);
    assertThat(before.get("percent").asInt()).isEqualTo(100);

    var request = Map.of("action", "SIMPLIFY", "level", "A2", "module", QUIZ);
    assertThat(send(HttpMethod.POST, "/api/v1/ai/rewrite", teacher, request)).hasStatus(200);

    JsonNode after = body(send(HttpMethod.GET, "/api/v1/ai/usage", teacher, null));
    assertThat(after.get("remaining").asLong()).isLessThan(100_000);
  }

  @Test
  void reportsHealthy() {
    assertThat(send(HttpMethod.GET, "/actuator/health", null, null)).hasStatus(200);
  }
}
