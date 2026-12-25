package com.polspeak.ai.budget.infrastructure;

import com.polspeak.ai.budget.domain.BudgetUnavailableException;
import com.polspeak.ai.budget.domain.ReservationTooLargeException;
import com.polspeak.ai.budget.domain.TokenBuckets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** The buckets shared by all copies of the service, each changed by one script. */
public class RedisTokenBuckets implements TokenBuckets {

  private static final Logger LOG = LoggerFactory.getLogger(RedisTokenBuckets.class);

  /** Returns the milliseconds to wait and the level. An unused bucket is full after a day. */
  @SuppressWarnings("rawtypes")
  private static final RedisScript<List> SCRIPT =
      RedisScript.of(
          """
          local now, capacity, amount = tonumber(ARGV[1]), tonumber(ARGV[2]), tonumber(ARGV[3])
          local day = 86400000
          local state = redis.call('HMGET', KEYS[1], 'level', 'at')
          local level = tonumber(state[1]) or capacity
          local at = tonumber(state[2]) or now
          if now > at then
            level = math.min(capacity, level + (now - at) * capacity / day)
            at = now
          end
          local wait = 0
          if ARGV[4] == 'give' then
            level = math.min(capacity, level + amount)
          elseif level >= amount then
            if ARGV[4] == 'take' then level = level - amount end
          else
            wait = math.ceil((amount - level) * day / capacity)
          end
          redis.call('HSET', KEYS[1], 'level', string.format('%.17g', level),
              'at', string.format('%.0f', at))
          redis.call('PEXPIRE', KEYS[1], day)
          return {wait, math.floor(level)}
          """,
          List.class);

  private final StringRedisTemplate redis;
  private final long capacity;

  public RedisTokenBuckets(StringRedisTemplate redis, long dailyBudget) {
    this.redis = redis;
    this.capacity = dailyBudget / 2;
  }

  @Override
  public long capacity() {
    return capacity;
  }

  @Override
  public long available(UUID teacher, Instant now) {
    return run(teacher, 0, "peek", now).get(1);
  }

  @Override
  public Duration waitFor(UUID teacher, long amount, Instant now) {
    requireCoverable(amount);
    return Duration.ofMillis(run(teacher, amount, "peek", now).getFirst());
  }

  @Override
  public Duration reserve(UUID teacher, long amount, Instant now) {
    requireCoverable(amount);
    return Duration.ofMillis(run(teacher, amount, "take", now).getFirst());
  }

  @Override
  public void giveBack(UUID teacher, long amount, Instant now) {
    try {
      run(teacher, amount, "give", now);
    } catch (BudgetUnavailableException e) {
      // The call has been made; the unused part comes back with the refill.
      LOG.warn("Redis is not available, {} units were not returned", amount);
    }
  }

  private void requireCoverable(long amount) {
    if (amount > capacity) {
      throw new ReservationTooLargeException();
    }
  }

  private List<Long> run(UUID teacher, long amount, String mode, Instant now) {
    try {
      List<?> result =
          redis.execute(
              SCRIPT,
              List.of("ai:budget:" + teacher),
              Long.toString(now.toEpochMilli()),
              Long.toString(capacity),
              Long.toString(amount),
              mode);
      return result.stream().map(Long.class::cast).toList();
    } catch (DataAccessException e) {
      throw new BudgetUnavailableException(e);
    }
  }
}
