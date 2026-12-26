package com.polspeak.ai.budget;

import com.polspeak.ai.budget.domain.TokenBucket;
import com.polspeak.ai.budget.domain.TokenBuckets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The buckets without Redis. */
public final class InMemoryBuckets implements TokenBuckets {

  private final Map<UUID, TokenBucket> buckets = new HashMap<>();
  private final long dailyBudget;

  public InMemoryBuckets(long dailyBudget) {
    this.dailyBudget = dailyBudget;
  }

  @Override
  public long capacity() {
    return dailyBudget / 2;
  }

  @Override
  public long available(UUID teacher, Instant now) {
    return bucket(teacher, now).available(now);
  }

  @Override
  public Duration waitFor(UUID teacher, long amount, Instant now) {
    return bucket(teacher, now).waitFor(amount, now);
  }

  @Override
  public Duration reserve(UUID teacher, long amount, Instant now) {
    return bucket(teacher, now).reserve(amount, now);
  }

  @Override
  public void giveBack(UUID teacher, long amount, Instant now) {
    bucket(teacher, now).giveBack(amount, now);
  }

  private TokenBucket bucket(UUID teacher, Instant now) {
    return buckets.computeIfAbsent(teacher, _ -> new TokenBucket(dailyBudget, now));
  }
}
