package com.polspeak.user.authentication;

import com.polspeak.common.web.ProblemException;
import com.polspeak.user.UserProperties;
import com.polspeak.user.api.ServiceTokensApi;
import com.polspeak.user.api.model.ServiceCredentialsDto;
import com.polspeak.user.api.model.ServiceTokenDto;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/** Gives other services a token of their own, so that internal addresses are never open. */
@RestController
class ServiceTokenController implements ServiceTokensApi {

  private final Map<String, String> secrets;
  private final TokenService tokens;

  ServiceTokenController(UserProperties properties, TokenService tokens) {
    this.secrets = properties.serviceAccounts();
    this.tokens = tokens;
  }

  @Override
  public ResponseEntity<ServiceTokenDto> createServiceToken(ServiceCredentialsDto credentials) {
    String secret = secrets.getOrDefault(credentials.getService(), "");
    if (secret.isBlank() || !sameText(secret, credentials.getSecret())) {
      throw new ProblemException(HttpStatus.UNAUTHORIZED, "Unknown service or wrong secret.");
    }
    var token = tokens.issueForService(credentials.getService());
    return ResponseEntity.ok(new ServiceTokenDto(token.getTokenValue(), token.getExpiresAt()));
  }

  /** Takes equally long wherever the texts differ. */
  private static boolean sameText(String a, String b) {
    return MessageDigest.isEqual(
        a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
  }
}
