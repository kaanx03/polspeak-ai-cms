package com.polspeak.common.web;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Gets the token for calls to other services and keeps it until shortly before it expires. */
public class ServiceTokens {

  private static final Duration MARGIN = Duration.ofMinutes(1);

  private record Credentials(String service, String secret) {}

  private record Token(String token, @JsonProperty("expires_at") Instant expiresAt) {}

  private final RestClient client;
  private final ServiceAccountProperties account;
  private final Clock clock;
  private @Nullable Token current;

  public ServiceTokens(RestClient client, ServiceAccountProperties account, Clock clock) {
    this.client = client;
    this.account = account;
    this.clock = clock;
  }

  /** The value of the header {@code Authorization}. */
  public synchronized String bearer() {
    Token token = current;
    if (token == null || clock.instant().isAfter(token.expiresAt().minus(MARGIN))) {
      token =
          client
              .post()
              .uri(account.tokenUrl())
              .contentType(MediaType.APPLICATION_JSON)
              .body(new Credentials(account.name(), account.secret()))
              .retrieve()
              .requiredBody(Token.class);
      current = token;
    }
    return "Bearer " + token.token();
  }
}
