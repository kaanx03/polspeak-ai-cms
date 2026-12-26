package com.polspeak.ai.provider.infrastructure;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.polspeak.ai.AiProperties;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.module.domain.QuizModule;
import com.polspeak.ai.module.domain.TextModule;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class OpenRouterLessonModelTest {

  @RegisterExtension
  static final WireMockExtension SERVER =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private static final String PATH = "/api/v1/chat/completions";
  private static final String LESSON =
      """
      {"title": "At the market", "description": "Buying food.",
       "text": {"text": "Anna buys apples."},
       "quiz": {"question": "What does Anna buy?",
                "options": [{"text": "Apples", "correct": true}, {"text": "Fish", "correct": false}]}}
      """;

  private final JsonMapper json = JsonMapper.builder().build();

  @Test
  void readsALessonAndTheTokensItUsed() {
    answer(okJson(completion(LESSON, "stop", null)));

    var reply = model("none").generate(prompt());

    assertThat(reply.content().title()).isEqualTo("At the market");
    assertThat(reply.content().modules())
        .containsExactly(
            new TextModule("text-1", "Anna buys apples.", null),
            new QuizModule(
                "quiz-1",
                "What does Anna buy?",
                List.of(
                    new QuizModule.Option("1", "Apples", true),
                    new QuizModule.Option("2", "Fish", false))));
    assertThat(reply.inputTokens()).isEqualTo(700);
    assertThat(reply.outputTokens()).isEqualTo(250);
  }

  @Test
  void asksForTheSchemaAndOnlyForProvidersThatFollowIt() {
    answer(okJson(completion(LESSON, "stop", null)));

    model("none").generate(prompt());

    SERVER.verify(
        postRequestedFor(urlEqualTo(PATH))
            .withHeader("Authorization", equalTo("Bearer test-key"))
            .withRequestBody(matchingJsonPath("$.model", equalTo("some/model")))
            .withRequestBody(matchingJsonPath("$.max_tokens", equalTo("1000")))
            .withRequestBody(matchingJsonPath("$.response_format.type", equalTo("json_schema")))
            .withRequestBody(
                matchingJsonPath("$.response_format.json_schema.strict", equalTo("true")))
            .withRequestBody(matchingJsonPath("$.provider.require_parameters", equalTo("true")))
            .withRequestBody(matchingJsonPath("$.provider.data_collection", equalTo("deny")))
            .withRequestBody(matchingJsonPath("$.reasoning.effort", equalTo("none"))));
    JsonNode sent = sentRequest();
    // Some models refuse these
    assertThat(sent.has("temperature")).isFalse();
    assertThat(sent.has("top_p")).isFalse();
    JsonNode shape = sent.at("/response_format/json_schema/schema");
    assertThat(shape.get("required").valueStream().map(JsonNode::asString))
        .containsExactly("title", "description", "text", "quiz");
    assertThat(shape.get("additionalProperties").asBoolean()).isFalse();
  }

  @Test
  void sendsNoWishForReasoningIfNoneIsSet() {
    answer(okJson(completion(LESSON, "stop", null)));

    model("").generate(prompt());

    assertThat(sentRequest().has("reasoning")).isFalse();
  }

  @Test
  void tellsTheModelWhyTheLastAnswerWasRejected() {
    answer(okJson(completion(LESSON, "stop", null)));

    model("none").generate(prompt().again(2, "A quiz has no question."));

    assertThat(sentRequest().at("/messages/1/content").asString())
        .contains("Topic: Food", "CEFR level: A2", "at most 333 words", "A quiz has no question.");
  }

  @Test
  void aRefusalIsNotReadAsALesson() {
    answer(okJson(completion(null, "stop", "I cannot help with that.")));

    assertUnusable("The AI refused to write this.");
  }

  @Test
  void aFilteredAnswerIsNotReadAsALesson() {
    answer(okJson(completion(LESSON, "content_filter", null)));

    assertUnusable("The AI refused to write this.");
  }

  @Test
  void aCutOffAnswerIsNotReadEvenIfItLooksComplete() {
    answer(okJson(completion(LESSON, "length", null)));

    assertUnusable("The answer was too long and was cut off.");
  }

  @ParameterizedTest
  @ValueSource(strings = {"Here is your lesson!", "{\"title\": \"No modules\"}", "[]", ""})
  void anAnswerWithAnotherShapeIsUnusable(String content) {
    answer(okJson(completion(content, "stop", null)));

    assertUnusable("The answer did not have the shape of a lesson.");
  }

  @Test
  void anAnswerThatEndsWithAnErrorCountsAsUnavailable() {
    answer(okJson(completion("{\"title\":", "error", null)));

    assertUnavailable("ended the answer early");
  }

  @Test
  void anErrorInsteadOfAnAnswerCountsAsUnavailable() {
    answer(okJson("{\"error\": {\"code\": 502, \"message\": \"Provider returned error\"}}"));

    assertUnavailable("OpenRouter");
  }

  @ParameterizedTest
  @CsvSource({
    "400, check the model",
    "401, check OPENROUTER_API_KEY",
    "402, no credit left",
    "404, no provider of this model",
    "429, too many requests",
    "500, it has a problem",
    "502, it has a problem",
    "503, no provider of this model"
  })
  void anErrorStatusIsExplainedAndNotTriedAgainHere(int status, String reason) {
    answer(error(status));

    assertUnavailable(reason);
    SERVER.verify(1, postRequestedFor(urlEqualTo(PATH)));
  }

  @Test
  void aBlockedRequestIsARefusal() {
    answer(error(403));

    assertThatThrownBy(() -> model("none").generate(prompt()))
        .isInstanceOf(ModelOutputException.class)
        .hasMessage("The AI refused this request.");
  }

  @Test
  void aSlowAnswerCountsAsUnavailable() {
    answer(okJson(completion(LESSON, "stop", null)).withFixedDelay(3_000));

    assertThatThrownBy(() -> model("none", Duration.ofMillis(300)).generate(prompt()))
        .isInstanceOf(ProviderUnavailableException.class);
  }

  @Test
  void theKeyAndTheTextOfAnErrorStayOutOfMessages() {
    answer(error(401));

    assertThatThrownBy(() -> model("none").generate(prompt()))
        .hasNoCause()
        .message()
        .doesNotContain("test-key", "secret detail");
    assertThat(settings("none").toString()).doesNotContain("test-key");
  }

  @ParameterizedTest
  @EnumSource(ModuleType.class)
  void theSchemaOfEveryModuleIsStrictAndMatchesTheModule(ModuleType type) {
    var schema = new LessonSchema(json);
    JsonNode shape = json.readTree(schema.of(List.of(type)));

    assertStrict(shape);
    var content = schema.read(example(shape).toString(), List.of(type));
    assertThat(content.modules()).hasSize(1);
    assertThat(content.modules().getFirst().moduleType()).isEqualTo(type);
    assertThat(content.modules().getFirst().visibleText()).contains("words");
  }

  @Test
  void theReservedInputCoversTheInstructionsAndTheSchema() {
    List<ModuleType> all = Arrays.asList(ModuleType.values());
    var prompt = LessonPrompt.lesson(CefrLevel.B1, all, "Food", List.of(), null, 1000);
    int characters =
        LessonInstructions.RULES.length()
            + new LessonInstructions(json).describe(prompt).length()
            + new LessonSchema(json).of(all).length();

    assertThat(prompt.estimatedInputTokens()).isGreaterThan(characters / 4);
  }

  private static void assertStrict(JsonNode shape) {
    if (shape.path("type").asString().equals("object")) {
      assertThat(shape.get("additionalProperties").asBoolean()).isFalse();
      assertThat(shape.get("required")).hasSameSizeAs(shape.get("properties"));
      shape.get("properties").forEach(OpenRouterLessonModelTest::assertStrict);
    } else if (shape.path("type").asString().equals("array")) {
      assertStrict(shape.get("items"));
    }
  }

  /** The smallest value that fits a schema. */
  private JsonNode example(JsonNode shape) {
    return switch (shape.get("type").asString()) {
      case "object" -> {
        var object = json.createObjectNode();
        shape
            .get("properties")
            .properties()
            .forEach(p -> object.set(p.getKey(), example(p.getValue())));
        yield object;
      }
      case "array" -> json.createArrayNode().add(example(shape.get("items")));
      case "boolean" -> json.getNodeFactory().booleanNode(true);
      default -> json.getNodeFactory().stringNode("words");
    };
  }

  private void assertUnusable(String reason) {
    var problem =
        catchThrowableOfType(ModelOutputException.class, () -> model("none").generate(prompt()));
    assertThat(problem).hasMessage(reason);
    assertThat(problem.inputTokens()).isEqualTo(700);
    assertThat(problem.outputTokens()).isEqualTo(250);
  }

  private void assertUnavailable(String reason) {
    assertThatThrownBy(() -> model("none").generate(prompt()))
        .isInstanceOf(ProviderUnavailableException.class)
        .hasMessageContaining(reason);
  }

  private JsonNode sentRequest() {
    return json.readTree(SERVER.getAllServeEvents().getFirst().getRequest().getBodyAsString());
  }

  private static void answer(ResponseDefinitionBuilder response) {
    SERVER.stubFor(post(PATH).willReturn(response));
  }

  private static ResponseDefinitionBuilder error(int status) {
    return aResponse()
        .withStatus(status)
        .withHeader("Content-Type", "application/json")
        .withBody("{\"error\": {\"code\": " + status + ", \"message\": \"secret detail\"}}");
  }

  /** An answer as OpenRouter sends it. */
  private String completion(String content, String finishReason, String refusal) {
    var message = json.createObjectNode().put("role", "assistant");
    message.put("content", content).put("refusal", refusal);
    var choice = json.createObjectNode().put("index", 0).put("finish_reason", finishReason);
    choice.put("native_finish_reason", finishReason).putNull("logprobs");
    choice.set("message", message);
    var answer = json.createObjectNode().put("id", "gen-1").put("object", "chat.completion");
    answer.put("created", 1_700_000_000).put("model", "some/model").put("provider", "Some");
    answer.putArray("choices").add(choice);
    answer.set(
        "usage",
        json.valueToTree(
            Map.of(
                "prompt_tokens",
                700,
                "completion_tokens",
                250,
                "total_tokens",
                950,
                "cost",
                0.0002)));
    return answer.toString();
  }

  private static LessonPrompt prompt() {
    return LessonPrompt.lesson(
        CefrLevel.A2, List.of(ModuleType.TEXT, ModuleType.QUIZ), "Food", List.of(), null, 1000);
  }

  private static AiProperties.OpenRouter settings(String reasoning) {
    return new AiProperties.OpenRouter(
        SERVER.baseUrl() + "/api/v1", "test-key", "some/model", reasoning, "", "none", "deny");
  }

  private OpenRouterLessonModel model(String reasoning) {
    return model(reasoning, Duration.ofSeconds(10));
  }

  private OpenRouterLessonModel model(String reasoning, Duration timeout) {
    return new OpenRouterLessonModel(settings(reasoning), timeout, json);
  }
}
