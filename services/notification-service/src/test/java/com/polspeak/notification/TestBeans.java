package com.polspeak.notification;

import java.time.Instant;
import java.util.UUID;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Tokens without signatures, which read "ROLE.user-id", and events that are only recorded. */
@TestConfiguration(proxyBeanMethods = false)
public class TestBeans {

  static String token(String role, UUID id) {
    return role + "." + id;
  }

  @Bean
  JwtDecoder jwtDecoder() {
    return token -> {
      int dot = token.indexOf('.');
      return Jwt.withTokenValue(token)
          .header("alg", "none")
          .subject(token.substring(dot + 1))
          .claim("role", token.substring(0, dot))
          .issuedAt(Instant.now())
          .expiresAt(Instant.now().plusSeconds(600))
          .build();
    };
  }

  @Bean
  @Primary
  RecordingEvents recordingEvents() {
    return new RecordingEvents();
  }
}
