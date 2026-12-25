package com.polspeak.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/** Settings of user-service, checked at start-up. */
@Validated
@ConfigurationProperties("polspeak")
public record UserProperties(
    @Valid @NotNull Token token,
    @NotNull Duration inviteCodeLifetime,
    @Valid @NotNull SignInLimits signInLimits,
    @Valid @NotNull StartAccounts startAccounts,
    @DefaultValue Map<String, String> serviceAccounts) {

  /**
   * How tokens are signed and stored.
   *
   * @param privateKey RSA key in PKCS #8 format, Base64 without line breaks, or {@code generate}
   *     for a new key at every start
   */
  public record Token(
      @NotBlank String privateKey, @NotNull Duration lifetime, boolean secureCookie) {}

  public record SignInLimits(
      @NotNull Duration window,
      @NotNull Duration pause,
      @Positive int failuresPerAccount,
      @Positive int accountsPerAddress) {}

  public record StartAccounts(
      @NotBlank String adminEmail,
      @NotBlank String adminPassword,
      boolean demo,
      @DefaultValue("") String demoPassword) {}
}
