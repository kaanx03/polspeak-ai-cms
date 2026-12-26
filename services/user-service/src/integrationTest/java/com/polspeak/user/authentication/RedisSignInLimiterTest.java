package com.polspeak.user.authentication;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class RedisSignInLimiterTest extends SignInLimiterContract {

  @Container
  private static final GenericContainer<?> REDIS =
      new GenericContainer<>("redis:8.6-alpine").withExposedPorts(6379);

  private static LettuceConnectionFactory connections;
  private static StringRedisTemplate redis;

  private final SignInLimiter limiter =
      new RedisSignInLimiter(redis, LIMITS, new InMemorySignInLimiter(LIMITS));

  @BeforeAll
  static void connect() {
    connections = connectTo(REDIS.getHost(), REDIS.getFirstMappedPort());
    redis = new StringRedisTemplate(connections);
  }

  @AfterAll
  static void disconnect() {
    connections.destroy();
  }

  @BeforeEach
  void forgetEverything() {
    redis.delete(redis.keys("*"));
  }

  @Override
  protected SignInLimiter limiter() {
    return limiter;
  }

  @Test
  void allCopiesOfTheServiceCountTogether() {
    var otherCopy = new RedisSignInLimiter(redis, LIMITS, new InMemorySignInLimiter(LIMITS));
    Instant now = Instant.now();
    for (int i = 0; i < 5; i++) {
      (i % 2 == 0 ? limiter : otherCopy).failed("both@example.org", "10.0.4.1", now);
    }
    assertThat(limiter.remainingPause("both@example.org", "10.0.4.2", now)).isPositive();
  }

  @Test
  void keepsNoAddressesInReadableForm() {
    limiter.failed("private@example.org", "10.0.5.1", Instant.now());

    assertThat(redis.keys("*")).isNotEmpty().noneMatch(k -> k.contains("private"));
    assertThat(redis.keys("*")).noneMatch(k -> k.contains("10.0.5.1"));
  }

  @Test
  void limitsStillWorkWithoutRedis() {
    LettuceConnectionFactory nowhere = connectTo("localhost", 1);
    try {
      var alone =
          new RedisSignInLimiter(
              new StringRedisTemplate(nowhere), LIMITS, new InMemorySignInLimiter(LIMITS));
      Instant now = Instant.now();
      for (int i = 0; i < 5; i++) {
        alone.failed("alone@example.org", "10.0.6.1", now);
      }
      assertThat(alone.remainingPause("alone@example.org", "10.0.6.2", now))
          .isEqualTo(Duration.ofMinutes(15));
    } finally {
      nowhere.destroy();
    }
  }

  private static LettuceConnectionFactory connectTo(String host, int port) {
    var factory = new LettuceConnectionFactory(host, port);
    factory.afterPropertiesSet();
    factory.start();
    return factory;
  }
}
