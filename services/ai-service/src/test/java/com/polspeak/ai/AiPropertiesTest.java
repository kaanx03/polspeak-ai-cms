package com.polspeak.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class AiPropertiesTest {

  @Configuration
  @EnableConfigurationProperties(AiProperties.class)
  static class Settings {}

  private final ApplicationContextRunner service =
      new ApplicationContextRunner().withUserConfiguration(Settings.class);

  @Test
  void theFakeProviderIsTheDefaultAndNeedsNoKey() {
    service.run(
        context -> assertThat(context.getBean(AiProperties.class).provider()).isEqualTo("fake"));
  }

  @Test
  void openRouterWithoutAKeyStopsTheStart() {
    service
        .withPropertyValues("ai.provider=openrouter", "ai.openrouter.api-key=")
        .run(context ->
            assertThat(context)
                .getFailure()
                .rootCause()
                .hasMessageContaining("Set OPENROUTER_API_KEY"));
  }

  @Test
  void openRouterStartsWithAKey() {
    service
        .withPropertyValues("ai.provider=openrouter", "ai.openrouter.api-key=test-key")
        .run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void anUnknownRuleForKeepingTextsStopsTheStart() {
    service
        .withPropertyValues("ai.openrouter.data-collection=maybe")
        .run(context ->
            assertThat(context).getFailure().rootCause().hasMessageContaining("'maybe'"));
  }

  @Test
  void anUnknownProviderStopsTheStart() {
    service
        .withPropertyValues("ai.provider=other")
        .run(context ->
            assertThat(context).getFailure().rootCause().hasMessageContaining("'other'"));
  }
}
