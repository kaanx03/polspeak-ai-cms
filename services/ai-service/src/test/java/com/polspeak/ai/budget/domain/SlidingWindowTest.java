package com.polspeak.ai.budget.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;

class SlidingWindowTest {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");
  private static final Duration WINDOW = Duration.ofMinutes(10);

  @RepeatedTest(1000)
  void noStretchOfTheWindowHoldsMoreAcceptedEventsThanTheLimit(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    int[] pauses = random.ints(random.nextInt(61), 0, 201).toArray();
    var window = new SlidingWindow(5, WINDOW);
    List<Instant> accepted = new ArrayList<>();
    Instant now = START;
    for (int pause : pauses) {
      now = now.plusSeconds(pause);
      Instant start = now.minus(WINDOW);
      long inWindow = accepted.stream().filter(t -> t.isAfter(start)).count();

      Duration wait = window.tryAdd(now);

      assertThat(wait.isZero()).isEqualTo(inWindow < 5);
      if (wait.isZero()) {
        accepted.add(now);
      }
    }
  }

  @Test
  void aRefusalLastsUntilTheOldestEventLeaves() {
    var window = new SlidingWindow(2, WINDOW);
    window.tryAdd(START);
    window.tryAdd(START.plusSeconds(100));

    assertThat(window.tryAdd(START.plusSeconds(200))).isEqualTo(Duration.ofSeconds(400));
    assertThat(window.tryAdd(START.plusSeconds(600))).isZero();
  }
}
