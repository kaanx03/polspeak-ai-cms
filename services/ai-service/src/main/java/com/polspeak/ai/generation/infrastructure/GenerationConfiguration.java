package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.generation.domain.ContextPacker;
import com.polspeak.ai.generation.domain.RetryPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class GenerationConfiguration {

  @Bean
  ContextPacker contextPacker(AiProperties properties) {
    var context = properties.context();
    return new ContextPacker(context.excerpts(), context.tokens());
  }

  @Bean
  RetryPolicy retryPolicy(AiProperties properties) {
    var generation = properties.generation();
    return new RetryPolicy(generation.firstPause(), generation.maxPause(), generation.failAfter());
  }
}
