package com.polspeak.user.authentication;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Short-lived values that all copies of the service and the gateway need. */
interface SharedState {

  void put(String key, String value, Duration lifetime);

  @Nullable String get(String key);

  /** The normal case: shared through Redis. */
  record InRedis(StringRedisTemplate redis) implements SharedState {

    @Override
    public void put(String key, String value, Duration lifetime) {
      redis.opsForValue().set(key, value, lifetime);
    }

    @Override
    public @Nullable String get(String key) {
      return redis.opsForValue().get(key);
    }
  }

  /** For the profile "lab", which runs as a single copy without Redis. */
  final class InMemory implements SharedState {

    private record Value(String text, Instant expiresAt) {}

    private final Map<String, Value> values = new ConcurrentHashMap<>();
    private final Clock clock;

    InMemory(Clock clock) {
      this.clock = clock;
    }

    @Override
    public void put(String key, String value, Duration lifetime) {
      Instant now = clock.instant();
      values.values().removeIf(v -> v.expiresAt().isBefore(now));
      values.put(key, new Value(value, now.plus(lifetime)));
    }

    @Override
    public @Nullable String get(String key) {
      Value value = values.get(key);
      return value == null || value.expiresAt().isBefore(clock.instant()) ? null : value.text();
    }
  }
}
