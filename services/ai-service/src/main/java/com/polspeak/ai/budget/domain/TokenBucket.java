package com.polspeak.ai.budget.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * The budget of one teacher. It holds at most half of the daily budget and gains that much again
 * every day, little by little.
 */
public final class TokenBucket {

  private static final double DAY_MILLIS = Duration.ofDays(1).toMillis();

  private final long capacity;
  private double level;
  private Instant updatedAt;

  /** A full bucket. */
  public TokenBucket(long dailyBudget, Instant now) {
    this.capacity = dailyBudget / 2;
    this.level = capacity;
    this.updatedAt = now;
  }

  public long capacity() {
    return capacity;
  }

  public long available(Instant now) {
    refill(now);
    return (long) Math.floor(level);
  }

  /** How long until this much is there. Zero means now. */
  public Duration waitFor(long amount, Instant now) {
    if (amount > capacity) {
      throw new ReservationTooLargeException();
    }
    refill(now);
    double missing = amount - level;
    return missing <= 0
        ? Duration.ZERO
        : Duration.ofMillis((long) Math.ceil(missing * DAY_MILLIS / (double) capacity));
  }

  /** Takes the amount if it is there, else says how long it takes until it is. */
  public Duration reserve(long amount, Instant now) {
    Duration wait = waitFor(amount, now);
    if (wait.isZero()) {
      level -= amount;
    }
    return wait;
  }

  public void giveBack(long amount, Instant now) {
    refill(now);
    level = Math.min((double) capacity, level + amount);
  }

  private void refill(Instant now) {
    if (now.isAfter(updatedAt)) {
      double elapsed = Duration.between(updatedAt, now).toMillis();
      level = Math.min((double) capacity, level + elapsed * capacity / DAY_MILLIS);
      updatedAt = now;
    }
  }
}
