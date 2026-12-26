package com.polspeak.ai.budget.infrastructure;

import com.polspeak.ai.budget.domain.BudgetUnavailableException;
import com.polspeak.ai.budget.domain.JobLimiter;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** The sliding window of each teacher as a sorted set, checked and filled by one script. */
public class RedisJobLimiter implements JobLimiter {

  private static final RedisScript<Long> SCRIPT =
      RedisScript.of(
          """
          local now, window = tonumber(ARGV[1]), tonumber(ARGV[2])
          redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', now - window)
          if redis.call('ZCARD', KEYS[1]) >= tonumber(ARGV[3]) then
            local oldest = redis.call('ZRANGE', KEYS[1], 0, 0, 'WITHSCORES')
            return tonumber(oldest[2]) + window - now
          end
          redis.call('ZADD', KEYS[1], now, ARGV[4])
          redis.call('PEXPIRE', KEYS[1], window)
          return 0
          """,
          Long.class);

  private final StringRedisTemplate redis;
  private final int limit;
  private final Duration window;

  public RedisJobLimiter(StringRedisTemplate redis, int limit, Duration window) {
    this.redis = redis;
    this.limit = limit;
    this.window = window;
  }

  @Override
  public Duration tryAccept(UUID teacher, Instant now) {
    try {
      Long wait =
          redis.execute(
              SCRIPT,
              List.of("ai:jobs:" + teacher),
              Long.toString(now.toEpochMilli()),
              Long.toString(window.toMillis()),
              Integer.toString(limit),
              UUID.randomUUID().toString());
      return Duration.ofMillis(Objects.requireNonNull(wait));
    } catch (DataAccessException e) {
      throw new BudgetUnavailableException(e);
    }
  }
}
