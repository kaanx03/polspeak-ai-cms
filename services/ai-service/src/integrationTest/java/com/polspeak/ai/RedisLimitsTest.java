package com.polspeak.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.ai.budget.domain.SlidingWindow;
import com.polspeak.ai.budget.domain.TokenBucket;
import com.polspeak.ai.budget.infrastructure.RedisJobLimiter;
import com.polspeak.ai.budget.infrastructure.RedisTokenBuckets;
import java.time.Duration;
import java.time.Instant;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

/** The scripts follow the same rules as the plain classes. */
class RedisLimitsTest extends AbstractApiTest {

  private static final long DAILY = 200_000;

  @Autowired private StringRedisTemplate redis;

  @Test
  void theBucketScriptAgreesWithTheClass() {
    var shared = new RedisTokenBuckets(redis, DAILY);
    var random = new Random(7);
    UUID teacher = UUID.randomUUID();
    Instant now = Instant.parse("2027-01-01T00:00:00Z");
    var plain = new TokenBucket(DAILY, now);
    for (int i = 0; i < 100; i++) {
      now = now.plusSeconds(random.nextInt(5_000));
      long amount = 1L + random.nextInt(40_000);
      if (random.nextBoolean()) {
        assertThat(shared.reserve(teacher, amount, now)).isEqualTo(plain.reserve(amount, now));
      } else {
        shared.giveBack(teacher, amount, now);
        plain.giveBack(amount, now);
      }
      assertThat(shared.available(teacher, now)).isEqualTo(plain.available(now));
    }
  }

  @Test
  void theWindowScriptAgreesWithTheClass() {
    var window = Duration.ofMinutes(5);
    var shared = new RedisJobLimiter(redis, 3, window);
    var plain = new SlidingWindow(3, window);
    var random = new Random(11);
    UUID teacher = UUID.randomUUID();
    Instant now = Instant.parse("2027-01-01T00:00:00Z");
    for (int i = 0; i < 100; i++) {
      now = now.plusSeconds(random.nextInt(150));
      assertThat(shared.tryAccept(teacher, now)).isEqualTo(plain.tryAdd(now));
    }
  }
}
