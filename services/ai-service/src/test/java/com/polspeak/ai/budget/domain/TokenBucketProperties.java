package com.polspeak.ai.budget.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Combinators;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;

class TokenBucketProperties {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");
  private static final long DAILY = 200_000;

  record Call(int pauseSeconds, int amount, int returnedPercent) {}

  @Property
  void neverGivesOutMoreThanCapacityRefillAndReturns(@ForAll("calls") List<Call> calls) {
    var bucket = new TokenBucket(DAILY, START);
    Instant now = START;
    long reserved = 0;
    long returned = 0;
    for (Call call : calls) {
      now = now.plusSeconds(call.pauseSeconds());
      if (bucket.reserve(call.amount(), now).isZero()) {
        reserved += call.amount();
        long back = (long) call.amount() * call.returnedPercent() / 100;
        bucket.giveBack(back, now);
        returned += back;
      }
      double refilled =
          Duration.between(START, now).toSeconds() * (double) bucket.capacity() / 86_400;
      assertThat((double) reserved)
          .isLessThanOrEqualTo(bucket.capacity() + refilled + returned + 1);
      assertThat(bucket.available(now)).isBetween(0L, bucket.capacity());
    }
  }

  @Property
  void withoutCallsTheLevelDependsOnlyOnTime(
      @ForAll @IntRange(min = 0, max = 100_000) int seconds,
      @ForAll @IntRange(min = 1, max = 20) int looks) {
    var watched = new TokenBucket(DAILY, START);
    var left = new TokenBucket(DAILY, START);
    watched.reserve(100_000, START);
    left.reserve(100_000, START);

    for (int i = 1; i <= looks; i++) {
      watched.available(START.plusSeconds((long) seconds * i / looks));
    }

    Instant end = START.plusSeconds(seconds);
    assertThat(watched.available(end)).isBetween(left.available(end) - 1, left.available(end) + 1);
  }

  @Provide
  Arbitrary<List<Call>> calls() {
    return Combinators.combine(
            Arbitraries.integers().between(0, 20_000),
            Arbitraries.integers().between(1, 100_000),
            Arbitraries.integers().between(0, 100))
        .as(Call::new)
        .list()
        .ofMaxSize(30);
  }
}
