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

/** Wraps the chosen provider: budget, then time limit and circuit breaker, then cost log. */
@Configuration(proxyBeanMethods = false)
class ProviderConfiguration {

  @Bean
  GuardedLessonModel guardedLessonModel(JsonMapper json, AiProperties properties) {
    LessonModel chosen =
        "openrouter".equals(properties.provider())
            ? new OpenRouterLessonModel(properties.openrouter(), properties.call().timeout(), json)
            : new FakeLessonModel(json);
    return new GuardedLessonModel(new CostLoggingLessonModel(chosen), properties.call().timeout());
  }

  @Bean
  LessonModels lessonModels(
      GuardedLessonModel model, TokenBuckets buckets, TokenCost cost, Clock clock) {
    return teacher -> new BudgetedLessonModel(model, buckets, cost, clock, teacher);
  }
}
