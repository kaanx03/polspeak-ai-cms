package com.polspeak.ai;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

class GenerationApiTest extends AbstractApiTest {

  private static final String PATH = "/api/v1/ai/generations";

  @RegisterExtension
  static final WireMockExtension CONTENT =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  @DynamicPropertySource
  static void contentService(DynamicPropertyRegistry registry) {
    registry.add(
        "spring.cloud.discovery.client.simple.instances.content-service[0].uri", CONTENT::baseUrl);
  }

  @Autowired private List<EventHandler> handlers;

  private final String teacher = teacher();

  @BeforeEach
  void topicExists() {
    when(serviceTokens.bearer()).thenReturn("Bearer service-token");
    CONTENT.stubFor(
        get(urlPathMatching("/internal/topics/.*"))
            .willReturn(
                okJson(
                    "{\"title\":\"Food\",\"level\":\"B1\",\"category\":\"VOCABULARY\",\"description\":\"\"}")));
    CONTENT.stubFor(post("/internal/lessons/similar").willReturn(okJson("[]")));
    CONTENT.stubFor(post("/internal/lessons/duplicates").willReturn(okJson("[]")));
  }

  @Test
  void anAcceptedRequestBecomesACompletedDraft() {
    MvcTestResult accepted = request(teacher, null);
    assertThat(accepted).hasStatus(202);
    assertThat(body(accepted).get("status").asString()).isEqualTo("REQUESTED");
    UUID id = idIn(accepted);
    assertThat(publisher.of(id))
        .extracting(Published::type)
        .containsExactly("generation.requested");

    work(id);
    work(id); // a repeated event has no second effect

    JsonNode done = read(id);
    assertThat(done.get("status").asString()).isEqualTo("COMPLETED");
    assertThat(done.get("topic_title").asString()).isEqualTo("Food");
    assertThat(done.get("attempts").asInt()).isEqualTo(1);
    assertThat(publisher.of(id))
        .extracting(Published::type)
        .containsExactly("generation.requested", "generation.completed");

    UUID lesson = UUID.randomUUID();
    deliver(
        "lesson.draft-created",
        Map.of("job_id", id, "owner_id", idOf(teacher), "lesson_id", lesson));
    assertThat(read(id).get("lesson_id").asString()).isEqualTo(lesson.toString());
  }

  @Test
  void aBrokenAnswerIsGeneratedAgain() {
    UUID id = idIn(request(teacher, "[fake:two-correct]"));

    work(id);

    assertThat(read(id).get("status").asString()).isEqualTo("COMPLETED");
    assertThat(read(id).get("attempts").asInt()).isEqualTo(2);
  }

  @Test
  void afterThreeBrokenAnswersTheTeacherSeesWhyAndCanRetry() {
    UUID id = idIn(request(teacher, "[fake:always-broken]"));

    work(id);

    JsonNode failed = read(id);
    assertThat(failed.get("status").asString()).isEqualTo("FAILED");
    assertThat(failed.get("failure_reason").asString()).contains("Attempt 3", "correct option");
    assertThat(publisher.of(id)).extracting(Published::type).contains("generation.failed");

    MvcTestResult again = send(HttpMethod.POST, PATH + "/" + id + "/retry", teacher, null);
    assertThat(again).hasStatus(202);
    assertThat(idIn(again)).isNotEqualTo(id);
  }

  @Test
  void anUnavailableProviderOrContentServiceDefersTheJob() {
    UUID down = idIn(request(teacher, "[fake:down]"));
    work(down);
    assertThat(read(down).get("status").asString()).isEqualTo("DEFERRED");

    CONTENT.stubFor(
        get(urlPathMatching("/internal/topics/.*")).willReturn(aResponse().withStatus(500)));
    UUID noTopic = idIn(request(teacher, null));
    work(noTopic);
    assertThat(read(noTopic).get("status").asString()).isEqualTo("DEFERRED");
  }

  @Test
  void aLessonThatRepeatsAnotherIsGeneratedAgain() {
    CONTENT.stubFor(
        post("/internal/lessons/duplicates")
            .inScenario("repeat")
            .whenScenarioStateIs(Scenario.STARTED)
            .willSetStateTo("changed")
            .willReturn(okJson("[{\"title\":\"My food\",\"similarity\":0.8}]")));
    CONTENT.stubFor(
        post("/internal/lessons/duplicates")
            .inScenario("repeat")
            .whenScenarioStateIs("changed")
            .willReturn(okJson("[]")));
    UUID id = idIn(request(teacher, null));

    work(id);

    assertThat(read(id).get("status").asString()).isEqualTo("COMPLETED");
    assertThat(read(id).get("attempts").asInt()).isEqualTo(2);
    CONTENT.verify(
        2,
        postRequestedFor(urlEqualTo("/internal/lessons/duplicates"))
            .withRequestBody(matchingJsonPath("$.owner_id", equalTo(idOf(teacher).toString()))));
  }

  @Test
  void withoutSimilarLessonsItGoesOnButWithoutTheDuplicateCheckItWaits() {
    CONTENT.stubFor(post("/internal/lessons/similar").willReturn(aResponse().withStatus(400)));
    UUID id = idIn(request(teacher, null));
    work(id);
    assertThat(read(id).get("status").asString()).isEqualTo("COMPLETED");

    CONTENT.stubFor(post("/internal/lessons/duplicates").willReturn(aResponse().withStatus(400)));
    UUID unchecked = idIn(request(teacher, null));
    work(unchecked);
    assertThat(read(unchecked).get("status").asString()).isEqualTo("DEFERRED");
  }

  @Test
  void anUnknownTopicFailsTheJob() {
    CONTENT.stubFor(
        get(urlPathMatching("/internal/topics/.*")).willReturn(aResponse().withStatus(404)));
    UUID id = idIn(request(teacher, null));

    work(id);

    assertThat(read(id).get("status").asString()).isEqualTo("FAILED");
  }

  @Test
  void onlyTeachersAskAndOnlyTheOwnerSees() {
    UUID id = idIn(request(teacher, null));

    assertThat(send(HttpMethod.GET, PATH + "/" + id, teacher(), null)).hasStatus(404);
    assertThat(send(HttpMethod.POST, PATH + "/" + id + "/retry", teacher(), null)).hasStatus(404);
    assertThat(send(HttpMethod.POST, PATH + "/" + id + "/retry", teacher, null)).hasStatus(409);
    assertThat(send(HttpMethod.GET, PATH, null, null)).hasStatus(401);
    assertThat(send(HttpMethod.GET, PATH, "STUDENT." + UUID.randomUUID(), null)).hasStatus(403);
    assertThat(body(send(HttpMethod.GET, PATH, teacher, null)).get("total").asInt()).isEqualTo(1);
    assertThat(body(send(HttpMethod.GET, PATH, teacher(), null)).get("total").asInt()).isZero();
  }

  @Test
  void aKindChosenTwiceIsRefused() {
    var twice = settings(List.of("text", "text"), null);

    assertThat(send(HttpMethod.POST, PATH, teacher, twice)).hasStatus(422);
  }

  @Test
  void theEleventhRequestInAShortTimeHasToWait() {
    for (int i = 0; i < 10; i++) {
      assertThat(request(teacher, null)).hasStatus(202);
    }

    MvcTestResult refused = request(teacher, null);

    assertThat(refused).hasStatus(429);
    assertThat(Integer.parseInt(refused.getResponse().getHeader("Retry-After"))).isBetween(1, 300);
    assertThat(body(refused).get("detail").asString()).contains("minute");
  }

  private MvcTestResult request(String token, String note) {
    return send(
        HttpMethod.POST, PATH, token, settings(List.of("text", "quiz", "fill_in_blank"), note));
  }

  private static Map<String, Object> settings(List<String> types, String note) {
    return Map.of(
        "level",
        "B1",
        "topic_id",
        UUID.randomUUID(),
        "length",
        "SHORT",
        "module_types",
        types,
        "note",
        note == null ? "" : note);
  }

  private UUID idIn(MvcTestResult result) {
    return UUID.fromString(body(result).get("id").asString());
  }

  private JsonNode read(UUID id) {
    return body(send(HttpMethod.GET, PATH + "/" + id, teacher, null));
  }

  private void work(UUID id) {
    deliver("generation.requested", Map.of("job_id", id));
  }

  private void deliver(String type, Map<String, Object> payload) {
    var event =
        new EventEnvelope<JsonNode>(
            UUID.randomUUID(), type, 1, Instant.now(), "test", null, json.valueToTree(payload));
    handlers.stream().filter(h -> h.types().contains(type)).forEach(h -> h.handle(event));
  }
}
