package com.polspeak.ai.budget.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TokenBucketTest {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");

  @Test
  void reservesReturnsAndRefillsUpToItsCapacity() {
    var bucket = new TokenBucket(200_000, START);

    assertThat(bucket.reserve(30_000, START)).isZero();
    assertThat(bucket.available(START)).isEqualTo(70_000);
    bucket.giveBack(8_000, START);
    assertThat(bucket.available(START)).isEqualTo(78_000);
    assertThat(bucket.available(START.plus(Duration.ofHours(6)))).isEqualTo(100_000);
  }

  @Test
  void aRefusalSaysWhenTheAmountIsThere() {
    var bucket = new TokenBucket(200_000, START);
    bucket.reserve(90_000, START);

    assertThat(bucket.reserve(30_000, START)).isEqualTo(Duration.ofMinutes(288));
    assertThat(bucket.available(START)).isEqualTo(10_000);
  }

  @Test
  void moreThanTheCapacityCanNeverBeReserved() {
    var bucket = new TokenBucket(200_000, START);

    assertThatThrownBy(() -> bucket.reserve(100_001, START))
        .isInstanceOf(ReservationTooLargeException.class);
  }

  @Test
  void waitingTimesAreSaidInWords() {
    assertThat(Waits.describe(Duration.ofMinutes(288))).isEqualTo("4 hours 48 minutes");
    assertThat(Waits.describe(Duration.ofSeconds(1))).isEqualTo("1 minute");
  }
}
