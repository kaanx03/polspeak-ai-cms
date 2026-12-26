package com.polspeak.ai;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** The settings under {@code ai}. */
@ConfigurationProperties("ai")
public record AiProperties(
    @DefaultValue("fake") String provider,
    @DefaultValue OpenRouter openrouter,
    @DefaultValue Budget budget,
    @DefaultValue JobLimit jobLimit,
    @DefaultValue Call call,
    @DefaultValue Context context,
    @DefaultValue Generation generation,
    @DefaultValue Level level) {

  public AiProperties {
    switch (provider) {
      case "fake" -> {}
      case "openrouter" -> {
        if (openrouter.apiKey().isBlank()) {
          throw new IllegalStateException(
              "ai.provider is 'openrouter', but there is no key. Set OPENROUTER_API_KEY.");
        }
      }
      default ->
          throw new IllegalStateException(
              "ai.provider must be 'fake' or 'openrouter', but it is '" + provider + "'");
    }
  }

  /**
   * How to reach OpenRouter.
   *
   * @param reasoningEffort how much the model thinks before it writes; empty sends no wish
   */
  public record OpenRouter(
      @DefaultValue("https://openrouter.ai/api/v1") String baseUrl,
      @DefaultValue("") String apiKey,
      @DefaultValue("anthropic/claude-haiku-5.5") String model,
      @DefaultValue("none") String reasoningEffort) {

    /** Leaves out the key, so that it cannot reach a log. */
    @Override
    public String toString() {
      return "OpenRouter[baseUrl=" + baseUrl + ", model=" + model + "]";
    }
  }

  public record Budget(
      @DefaultValue("200000") long dailyUnits,
      @DefaultValue("1") long inputWeight,
      @DefaultValue("5") long outputWeight) {}

  public record JobLimit(@DefaultValue("10") int jobs, @DefaultValue("5m") Duration window) {}

  public record Call(
      @DefaultValue("60s") Duration timeout,
      @DefaultValue("2000") int shortLessonTokens,
      @DefaultValue("3000") int normalLessonTokens,
      @DefaultValue("4000") int longLessonTokens,
      @DefaultValue("800") int blockTokens) {}

  /** Parts of similar lessons in a prompt. */
  public record Context(@DefaultValue("20") int excerpts, @DefaultValue("3000") int tokens) {}

  public record Generation(
      @DefaultValue("5m") Duration staleAfter,
      @DefaultValue("10s") Duration firstPause,
      @DefaultValue("2m") Duration maxPause,
      @DefaultValue("15m") Duration failAfter) {}

  public record Level(
      @DefaultValue("1.0") double tolerance, @DefaultValue("0.35") double maxUnlisted) {}
}
