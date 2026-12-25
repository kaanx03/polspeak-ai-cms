package com.polspeak.content;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ContentConfiguration {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }
}
