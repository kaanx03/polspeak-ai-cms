package com.polspeak.user.authentication;

import com.polspeak.user.UserProperties;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@Configuration
class AuthenticationConfiguration {

  /** BCrypt with a random salt. The name of the method is stored with each hash. */
  @Bean
  PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();
  }

  @Bean
  JwtDecoder jwtDecoder(TokenService tokens, EndedSessions endedSessions) {
    return tokens.decoder(endedSessions);
  }

  @Configuration
  @Profile("!lab")
  static class WithRedis {

    @Bean
    SharedState sharedState(StringRedisTemplate redis) {
      return new SharedState.InRedis(redis);
    }

    @Bean
    SignInLimiter signInLimiter(StringRedisTemplate redis, UserProperties properties) {
      var limits = properties.signInLimits();
      return new RedisSignInLimiter(redis, limits, new InMemorySignInLimiter(limits));
    }
  }

  @Configuration
  @Profile("lab")
  static class WithoutRedis {

    @Bean
    SharedState sharedState(Clock clock) {
      return new SharedState.InMemory(clock);
    }

    @Bean
    SignInLimiter signInLimiter(UserProperties properties) {
      return new InMemorySignInLimiter(properties.signInLimits());
    }
  }
}
