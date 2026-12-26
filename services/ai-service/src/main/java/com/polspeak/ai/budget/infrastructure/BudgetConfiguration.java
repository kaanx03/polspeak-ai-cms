package com.polspeak.ai.budget.infrastructure;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.budget.domain.JobLimiter;
import com.polspeak.ai.budget.domain.TokenBuckets;
import com.polspeak.ai.budget.domain.TokenCost;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

@Configuration(proxyBeanMethods = false)
class BudgetConfiguration {

  @Bean
  TokenCost tokenCost(AiProperties properties) {
    return new TokenCost(properties.budget().inputWeight(), properties.budget().outputWeight());
  }

  @Bean
  TokenBuckets tokenBuckets(StringRedisTemplate redis, AiProperties properties) {
    return new RedisTokenBuckets(redis, properties.budget().dailyUnits());
  }

  @Bean
  JobLimiter jobLimiter(StringRedisTemplate redis, AiProperties properties) {
    var limit = properties.jobLimit();
    return new RedisJobLimiter(redis, limit.jobs(), limit.window());
  }
}
