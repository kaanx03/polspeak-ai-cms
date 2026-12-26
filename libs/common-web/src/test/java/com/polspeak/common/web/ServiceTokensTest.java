package com.polspeak.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ServiceTokensTest {

  private static final URI ADDRESS = URI.create("http://user-service/internal/service-tokens");

  private static final Duration SECOND = Duration.ofSeconds(1);

  @Test
  void keepsATokenUntilOneMinuteBeforeItExpires() {
    RestClient.Builder builder = RestClient.builder();
    MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    answer(server, "first", "2030-01-01T10:10:00Z");
    answer(server, "second", "2030-01-01T10:20:00Z");
    Clock clock = mock();
    var account =
        new ServiceAccountProperties("ai-service", "test-secret", ADDRESS, SECOND, SECOND, SECOND);
    var tokens = new ServiceTokens(builder.build(), account, clock);

    when(clock.instant()).thenReturn(Instant.parse("2030-01-01T10:00:00Z"));
    assertThat(tokens.bearer()).isEqualTo("Bearer first");
    when(clock.instant()).thenReturn(Instant.parse("2030-01-01T10:09:00Z"));
    assertThat(tokens.bearer()).isEqualTo("Bearer first");
    when(clock.instant()).thenReturn(Instant.parse("2030-01-01T10:09:01Z"));
    assertThat(tokens.bearer()).isEqualTo("Bearer second");
    server.verify();
  }

  private static void answer(MockRestServiceServer server, String token, String expiresAt) {
    server
        .expect(requestTo(ADDRESS))
        .andExpect(content().json("{\"service\": \"ai-service\", \"secret\": \"test-secret\"}"))
        .andRespond(
            withSuccess(
                "{\"token\": \"%s\", \"expires_at\": \"%s\"}".formatted(token, expiresAt),
                MediaType.APPLICATION_JSON));
  }
}
