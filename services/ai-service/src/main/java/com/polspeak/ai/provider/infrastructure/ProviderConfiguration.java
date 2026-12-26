package com.polspeak.ai.provider.infrastructure;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.budget.domain.TokenBuckets;
import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonModels;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

/**
 * Wraps the chosen provider: fallback to a second model, then budget, then time limit and circuit
 * breaker, then cost log.
 */
@Configuration(proxyBeanMethods = false)
class ProviderConfiguration {

  @Bean
  GuardedModels guardedModels(JsonMapper json, AiProperties properties) {
    if (!"openrouter".equals(properties.provider())) {
      return new GuardedModels(guarded(new FakeLessonModel(json), properties), null);
    }
    AiProperties.OpenRouter settings = properties.openrouter();
    return new GuardedModels(
        openRouter(settings, json, properties),
        settings.fallbackModel().isBlank()
            ? null
            : openRouter(settings.forFallback(), json, properties));
  }

  /** Each model has its own reservation in the budget, because both may be paid for one prompt. */
  @Bean
  LessonModels lessonModels(
      GuardedModels models, TokenBuckets buckets, TokenCost cost, Clock clock) {
    return teacher -> {
      var main = new BudgetedLessonModel(models.main(), buckets, cost, clock, teacher);
      GuardedLessonModel fallback = models.fallback();
      return fallback == null
          ? main
          : new FallbackLessonModel(
              main, new BudgetedLessonModel(fallback, buckets, cost, clock, teacher));
    };
  }

  private static GuardedLessonModel openRouter(
      AiProperties.OpenRouter settings, JsonMapper json, AiProperties properties) {
    return guarded(
        new OpenRouterLessonModel(settings, properties.call().timeout(), json), properties);
  }

  private static GuardedLessonModel guarded(LessonModel model, AiProperties properties) {
    return new GuardedLessonModel(new CostLoggingLessonModel(model), properties.call().timeout());
  }
}
