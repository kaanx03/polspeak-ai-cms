package com.polspeak.ai.budget.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Size;

class SlidingWindowTest {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");
  private static final Duration WINDOW = Duration.ofMinutes(10);

  @Property
  void noStretchOfTheWindowHoldsMoreAcceptedEventsThanTheLimit(
      @ForAll @Size(max = 60) List<@IntRange(min = 0, max = 200) Integer> pauses) {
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

  @Property
  void aRefusalLastsUntilTheOldestEventLeaves() {
    var window = new SlidingWindow(2, WINDOW);
    window.tryAdd(START);
    window.tryAdd(START.plusSeconds(100));

    assertThat(window.tryAdd(START.plusSeconds(200))).isEqualTo(Duration.ofSeconds(400));
    assertThat(window.tryAdd(START.plusSeconds(600))).isZero();
  }
}
