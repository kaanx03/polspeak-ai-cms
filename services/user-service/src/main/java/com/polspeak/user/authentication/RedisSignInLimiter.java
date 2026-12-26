package com.polspeak.user.authentication;

import com.polspeak.user.UserProperties.SignInLimits;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

/** The same sliding window as {@link SlidingWindow}, shared by all copies of the service. */
class RedisSignInLimiter implements SignInLimiter {

  private static final Logger LOG = LoggerFactory.getLogger(RedisSignInLimiter.class);

  /** One script, so that parallel attempts cannot slip through between counting and pausing. */
  private static final RedisScript<Long> ADD =
      RedisScript.of(
          """
          local now, window = tonumber(ARGV[1]), tonumber(ARGV[2])
          redis.call('ZADD', KEYS[1], now, ARGV[5])
          redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', now - window)
          redis.call('PEXPIRE', KEYS[1], window)
          local count = redis.call('ZCARD', KEYS[1])
          if count >= tonumber(ARGV[3]) then
            redis.call('SET', KEYS[2], '1', 'PX', ARGV[4])
          end
          return count
          """,
          Long.class);

  private final StringRedisTemplate redis;
  private final SignInLimits limits;
  private final SignInLimiter fallback;

  RedisSignInLimiter(StringRedisTemplate redis, SignInLimits limits, SignInLimiter fallback) {
    this.redis = redis;
    this.limits = limits;
    this.fallback = fallback;
  }

  @Override
  public Duration remainingPause(String email, String address, Instant now) {
    try {
      long pause =
          Math.max(remaining(pauseKey("account", email)), remaining(pauseKey("address", address)));
      return Duration.ofMillis(pause);
    } catch (DataAccessException e) {
      return withoutRedis(e).remainingPause(email, address, now);
    }
  }

  @Override
  public void failed(String email, String address, Instant now) {
    try {
      add("account", email, limits.failuresPerAccount(), UUID.randomUUID().toString(), now);
      add("address", address, limits.accountsPerAddress(), hash(email), now);
    } catch (DataAccessException e) {
      withoutRedis(e).failed(email, address, now);
    }
  }

  @Override
  public void succeeded(String email) {
    try {
      redis.delete(windowKey("account", email));
    } catch (DataAccessException e) {
      withoutRedis(e).succeeded(email);
    }
  }

  private void add(String kind, String name, int limit, String member, Instant now) {
    redis.execute(
        ADD,
        List.of(windowKey(kind, name), pauseKey(kind, name)),
        Long.toString(now.toEpochMilli()),
        Long.toString(limits.window().toMillis()),
        Integer.toString(limit),
        Long.toString(limits.pause().toMillis()),
        member);
  }

  private long remaining(String key) {
    Long millis = redis.getExpire(key, TimeUnit.MILLISECONDS);
    return millis == null ? 0 : Math.max(0, millis); // negative when the key does not exist
  }

  private SignInLimiter withoutRedis(DataAccessException e) {
    LOG.warn("Redis is not available, sign-in limits are kept per copy: {}", e.getMessage());
    return fallback;
  }

  private static String windowKey(String kind, String name) {
    return "sign-in:failures:" + kind + ":" + hash(name);
  }

  private static String pauseKey(String kind, String name) {
    return "sign-in:pause:" + kind + ":" + hash(name);
  }

  /** Keeps e-mail and network addresses out of Redis. */
  private static String hash(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest, 0, 16);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
