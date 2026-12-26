package com.polspeak.ai.budget.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.Stream;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

class TokenBucketProperties {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");
  private static final long DAILY = 200_000;

  record Call(int pauseSeconds, int amount, int returnedPercent) {}

  /** What was reserved and not returned from a moment on. */
  private static final class Period {
    private final Instant start;
    private long used;

    Period(Instant start) {
      this.start = start;
    }
  }

  @RepeatedTest(1000)
  void noPeriodGivesOutMoreThanCapacityRefillAndReturns(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<Call> calls = calls(random);
    var bucket = new TokenBucket(DAILY, START);
    Instant now = START;
    List<Period> periods = new ArrayList<>();
    for (Call call : calls) {
      now = now.plusSeconds(call.pauseSeconds());
      periods.add(new Period(now));
      if (bucket.reserve(call.amount(), now).isZero()) {
        long back = (long) call.amount() * call.returnedPercent() / 100;
        bucket.giveBack(back, now);
        periods.forEach(p -> p.used += call.amount() - back);
      }
      for (Period period : periods) {
        double refilled =
            Duration.between(period.start, now).toSeconds() * (double) bucket.capacity() / 86_400;
        assertThat((double) period.used).isLessThanOrEqualTo(bucket.capacity() + refilled + 1);
      }
      assertThat(bucket.available(now)).isBetween(0L, bucket.capacity());
    }
  }

  @RepeatedTest(1000)
  void withoutCallsTheLevelDependsOnlyOnTime(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    int seconds = between(random, 0, 100_000);
    int looks = between(random, 1, 20);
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

  private static List<Call> calls(SplittableRandom random) {
    return Stream.generate(() ->
            new Call(
                between(random, 0, 20_000), between(random, 1, 100_000), between(random, 0, 100)))
        .limit(random.nextInt(31))
        .toList();
  }

  /** The smallest and the largest value come up more often, because errors hide there. */
  private static int between(SplittableRandom random, int smallest, int largest) {
    return switch (random.nextInt(20)) {
      case 0 -> smallest;
      case 1 -> largest;
      default -> random.nextInt(smallest, largest + 1);
    };
  }
}
