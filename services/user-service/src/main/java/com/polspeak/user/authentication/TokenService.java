package com.polspeak.user.authentication;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.polspeak.user.UserProperties;
import com.polspeak.user.account.User;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

/** Signs the tokens of PolSpeak (RS256) and publishes the key that checks them. */
@Service
public class TokenService {

  static final String SESSION_VERSION = "ver";

  private static final int MIN_KEY_BITS = 2048;
  private static final Duration SERVICE_TOKEN_LIFETIME = Duration.ofMinutes(10);

  private final RSAKey key;
  private final NimbusJwtEncoder encoder;
  private final UserProperties.Token settings;
  private final Clock clock;

  TokenService(UserProperties properties, Clock clock) {
    this.settings = properties.token();
    this.clock = clock;
    this.key = load(settings.privateKey());
    this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
  }

  String issue(User user) {
    return sign(user.getId(), user.getRole().name(), user.getSessionVersion(), settings.lifetime())
        .getTokenValue();
  }

  /** A short-lived token with the role SERVICE. The id is always the same for the same name. */
  Jwt issueForService(String service) {
    UUID id = UUID.nameUUIDFromBytes(service.getBytes(StandardCharsets.UTF_8));
    return sign(id, "SERVICE", 0, SERVICE_TOKEN_LIFETIME);
  }

  private Jwt sign(UUID subject, String role, int sessionVersion, Duration lifetime) {
    Instant now = clock.instant();
    var claims =
        JwtClaimsSet.builder()
            .issuer("polspeak")
            .id(UUID.randomUUID().toString())
            .subject(subject.toString())
            .claim("role", role)
            .claim(SESSION_VERSION, sessionVersion)
            .issuedAt(now)
            .expiresAt(now.plus(lifetime))
            .build();
    var header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(key.getKeyID()).build();
    return encoder.encode(JwtEncoderParameters.from(header, claims));
  }

  /** The public key only, in the standard format (JWKS). */
  Map<String, Object> publicKeys() {
    return new JWKSet(key.toPublicJWK()).toJSONObject();
  }

  JwtDecoder decoder(EndedSessions endedSessions) {
    try {
      NimbusJwtDecoder decoder =
          NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey())
              .signatureAlgorithm(SignatureAlgorithm.RS256)
              .build();
      decoder.setJwtValidator(
          new DelegatingOAuth2TokenValidator<>(
              JwtValidators.createDefault(), jwt -> checkSession(jwt, endedSessions)));
      return decoder;
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    }
  }

  private static OAuth2TokenValidatorResult checkSession(Jwt jwt, EndedSessions endedSessions) {
    Number version = jwt.getClaim(SESSION_VERSION);
    boolean ended =
        version == null
            || endedSessions.isEnded(jwt.getId(), jwt.getSubject(), version.longValue());
    return ended
        ? OAuth2TokenValidatorResult.failure(
            new OAuth2Error("invalid_token", "The session has ended", null))
        : OAuth2TokenValidatorResult.success();
  }

  private static RSAKey load(String privateKey) {
    try {
      RSAPrivateCrtKey secret;
      if (privateKey.equals("generate")) {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(MIN_KEY_BITS);
        secret = (RSAPrivateCrtKey) generator.generateKeyPair().getPrivate();
      } else {
        byte[] bytes = Base64.getDecoder().decode(privateKey);
        secret =
            (RSAPrivateCrtKey)
                KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(bytes));
      }
      if (secret.getModulus().bitLength() < MIN_KEY_BITS) {
        throw new IllegalStateException("JWT_PRIVATE_KEY needs at least 2048 bits");
      }
      var publicKey =
          (RSAPublicKey)
              KeyFactory.getInstance("RSA")
                  .generatePublic(
                      new RSAPublicKeySpec(secret.getModulus(), secret.getPublicExponent()));
      return new RSAKey.Builder(publicKey)
          .privateKey(secret)
          .keyUse(KeyUse.SIGNATURE)
          .keyIDFromThumbprint()
          .build();
    } catch (GeneralSecurityException | JOSEException | IllegalArgumentException e) {
      // The cause is left out, because it could contain a part of the key.
      throw new IllegalStateException(
          "JWT_PRIVATE_KEY is not an RSA key in PKCS #8 format, Base64 without line breaks");
    }
  }
}
