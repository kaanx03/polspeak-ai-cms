package com.polspeak.gateway;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the gateway.
 *
 * @param jwksUri address of the public key that checks tokens
 * @param frontendUrl where pages are served from
 */
@ConfigurationProperties("polspeak")
public record GatewayProperties(
    @NotNull URI jwksUri, @NotNull URI frontendUrl, @NotNull RequestLimit requestLimit) {

  /** Token bucket per user, or per address without a session. */
  public record RequestLimit(@Positive int perSecond, @Positive int burst) {}
}
