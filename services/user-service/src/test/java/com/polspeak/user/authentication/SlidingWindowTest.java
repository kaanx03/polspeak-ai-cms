package com.polspeak.user.authentication;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.SplittableRandom;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;

class SlidingWindowTest {

  private static final int LENGTH = 600;

  @Test
  void countsAllFailuresWithinTheWindow() {
    assertThat(countAfter(0, 60, 120, 300, 540)).isEqualTo(5);
  }

  @Test
  void forgetsTheFailureThatLeftTheWindow() {
    assertThat(countAfter(0, 200, 400, 590, 605)).isEqualTo(4);
  }

  @Test
  void anEventLeavesExactlyAtTheEndOfTheWindow() {
    assertThat(countAfter(0, 599)).isEqualTo(2);
    assertThat(countAfter(0, 600)).isEqualTo(1);
  }

  @Test
  void repeatedEventsWithOneKeyCountOnceAtTheirLatestTime() {
    var window = new SlidingWindow<String>(Duration.ofSeconds(LENGTH));
    window.add("a", at(0));
    window.add("b", at(10));
    assertThat(window.add("a", at(500))).isEqualTo(2);
    assertThat(window.count(at(700))).isEqualTo(1);
  }

  private record Failure(int second, String account) {}

  @RepeatedTest(1000)
  void agreesWithAScanOfAllEvents(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    var window = new SlidingWindow<String>(Duration.ofSeconds(LENGTH));
    int now = 0;
    var seen = new ArrayList<Failure>();
    for (int i = random.nextInt(61); i > 0; i--) {
      now += random.nextInt(401);
      var failure = new Failure(now, "abcde".substring(random.nextInt(5)).substring(0, 1));
      seen.add(failure);
      int border = now - LENGTH;
      long expected =
          seen.stream().filter(e -> e.second() > border).map(Failure::account).distinct().count();
      assertThat(window.add(failure.account(), at(now))).isEqualTo((int) expected);
    }
  }

  private static int countAfter(int... seconds) {
    var window = new SlidingWindow<Integer>(Duration.ofSeconds(LENGTH));
    int count = 0;
    for (int i = 0; i < seconds.length; i++) {
      count = window.add(i, at(seconds[i]));
    }
    return count;
  }

  private static Instant at(int seconds) {
    return Instant.ofEpochSecond(seconds);
  }
}
