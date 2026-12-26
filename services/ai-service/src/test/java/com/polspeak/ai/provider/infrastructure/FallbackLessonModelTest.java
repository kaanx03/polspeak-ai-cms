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

import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.polspeak.ai.AiProperties;
import com.polspeak.ai.budget.InMemoryBuckets;
import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import tools.jackson.databind.json.JsonMapper;

/** The whole chain of the real provider, with a simulated OpenRouter. */
class FallbackLessonModelTest {

  @RegisterExtension
  static final WireMockExtension SERVER =
      WireMockExtension.newInstance().options(wireMockConfig().dynamicPort()).build();

  private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");
  private static final String PATH = "/api/v1/chat/completions";
  private static final long FULL = 100_000;
  private static final long ONE_ANSWER = 700 + 5 * 250;

  private static final LessonPrompt PROMPT =
      LessonPrompt.lesson(CefrLevel.A2, List.of(ModuleType.TEXT), "Food", List.of(), null, 1000);

  private final JsonMapper json = JsonMapper.builder().build();
  private final UUID teacher = UUID.randomUUID();
  private InMemoryBuckets buckets = new InMemoryBuckets(2 * FULL);
  private GuardedModels models;

  @AfterEach
  void close() {
    models.close();
  }

  @Test
  void theFallbackIsNotAskedIfTheMainModelAnswers() {
    answer("main", lesson());

    var reply = chain("fallback").generate(PROMPT);

    assertThat(reply.model()).isEqualTo("main");
    assertThat(asked("fallback")).isZero();
    assertThat(spent()).isEqualTo(ONE_ANSWER);
  }

  @Test
  void aBusyMainModelIsReplacedAndCostsNothing() {
    answer("main", aResponse().withStatus(429));
    answer("fallback", lesson());

    var reply = chain("fallback").generate(PROMPT);

    assertThat(reply.model()).isEqualTo("fallback");
    assertThat(reply.outputTokens()).isEqualTo(250);
    assertThat(spent()).isEqualTo(ONE_ANSWER);
    SERVER.verify(
        postRequestedFor(urlEqualTo(PATH))
            .withRequestBody(matchingJsonPath("$.model", equalTo("fallback")))
            .withRequestBody(matchingJsonPath("$.reasoning.effort", equalTo("low")))
            .withRequestBody(matchingJsonPath("$.provider.data_collection", equalTo("allow"))));
  }

  @Test
  void aSlowMainModelIsReplaced() {
    answer("main", lesson().withFixedDelay(5_000));
    answer("fallback", lesson());

    assertThat(chain("fallback").generate(PROMPT).model()).isEqualTo("fallback");
  }

  @Test
  void anUnusableAnswerIsReplacedAndBothArePaid() {
    answer("main", completion("no lesson"));
    answer("fallback", lesson());

    var reply = chain("fallback").generate(PROMPT);

    assertThat(reply.model()).isEqualTo("fallback");
    assertThat(reply.inputTokens()).isEqualTo(1400);
    assertThat(reply.outputTokens()).isEqualTo(500);
    assertThat(spent()).isEqualTo(2 * ONE_ANSWER);
  }

  @Test
  void twoUnusableAnswersAreUnusableAndBothArePaid() {
    answer("main", completion("no lesson"));
    answer("fallback", completion("no lesson"));

    assertThatThrownBy(() -> chain("fallback").generate(PROMPT))
        .isInstanceOfSatisfying(
            ModelOutputException.class,
            e -> {
              assertThat(e.inputTokens()).isEqualTo(1400);
              assertThat(e.outputTokens()).isEqualTo(500);
            });
    assertThat(spent()).isEqualTo(2 * ONE_ANSWER);
  }

  @Test
  void anUnusableAnswerIsStillReportedIfTheFallbackIsDown() {
    answer("main", completion("no lesson"));
    answer("fallback", aResponse().withStatus(503));

    assertThatThrownBy(() -> chain("fallback").generate(PROMPT))
        .isInstanceOfSatisfying(
            ModelOutputException.class, e -> assertThat(e.outputTokens()).isEqualTo(250));
    assertThat(spent()).isEqualTo(ONE_ANSWER);
  }

  @Test
  void theFallbackIsNotAskedIfTheBudgetDoesNotAllowIt() {
    long oneReservation = PROMPT.largestCost(new TokenCost(1, 5));
    buckets = new InMemoryBuckets(2 * oneReservation);
    answer("main", completion("no lesson"));
    answer("fallback", lesson());

    assertThatThrownBy(() -> chain("fallback").generate(PROMPT))
        .isInstanceOf(ModelOutputException.class);
    assertThat(asked("fallback")).isZero();
  }

  @Test
  void bothModelsDownCountsAsUnavailableAndCostsNothing() {
    answer("main", aResponse().withStatus(429));
    answer("fallback", aResponse().withStatus(503));

    assertThatThrownBy(() -> chain("fallback").generate(PROMPT))
        .isInstanceOf(ProviderUnavailableException.class);
    assertThat(spent()).isZero();
  }

  @Test
  void withoutAFallbackTheErrorOfTheMainModelStays() {
    answer("main", aResponse().withStatus(429));

    assertThatThrownBy(() -> chain("").generate(PROMPT))
        .isInstanceOf(ProviderUnavailableException.class)
        .hasMessageContaining("429");
  }

  private LessonModel chain(String fallback) {
    var source =
        new MapConfigurationPropertySource(
            Map.of(
                "ai.provider", "openrouter",
                "ai.openrouter.base-url", SERVER.baseUrl() + "/api/v1",
                "ai.openrouter.api-key", "test-key",
                "ai.openrouter.model", "main",
                "ai.openrouter.fallback-model", fallback,
                "ai.openrouter.fallback-reasoning-effort", "low",
                "ai.openrouter.data-collection", "allow",
                "ai.call.timeout", "2s"));
    var properties = new Binder(source).bind("ai", AiProperties.class).get();
    var configuration = new ProviderConfiguration();
    models = configuration.guardedModels(json, properties);
    return configuration
        .lessonModels(models, buckets, new TokenCost(1, 5), Clock.fixed(NOW, ZoneOffset.UTC))
        .forTeacher(teacher);
  }

  private long spent() {
    return FULL - buckets.available(teacher, NOW);
  }

  private static int asked(String model) {
    return SERVER
        .findAll(
            postRequestedFor(urlEqualTo(PATH))
                .withRequestBody(matchingJsonPath("$.model", equalTo(model))))
        .size();
  }

  private static void answer(String model, ResponseDefinitionBuilder response) {
    SERVER.stubFor(
        post(urlEqualTo(PATH))
            .withRequestBody(matchingJsonPath("$.model", equalTo(model)))
            .willReturn(response));
  }

  private ResponseDefinitionBuilder lesson() {
    return completion(
        """
        {"title": "At the market", "description": "Buying food.",
         "text": {"text": "Anna buys apples."}}
        """);
  }

  private ResponseDefinitionBuilder completion(String content) {
    return okJson(
        json.writeValueAsString(
            Map.of(
                "id",
                "gen-1",
                "object",
                "chat.completion",
                "created",
                1,
                "model",
                "any",
                "choices",
                List.of(
                    Map.of(
                        "index",
                        0,
                        "finish_reason",
                        "stop",
                        "message",
                        Map.of("role", "assistant", "content", content))),
                "usage",
                Map.of("prompt_tokens", 700, "completion_tokens", 250, "total_tokens", 950))));
  }
}
