package com.polspeak.user.authentication;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.Tuple;
import net.jqwik.api.Tuple.Tuple2;

class SlidingWindowTest {

  private static final int LENGTH = 600;

  @Example
  void countsAllFailuresWithinTheWindow() {
    assertThat(countAfter(0, 60, 120, 300, 540)).isEqualTo(5);
  }

  @Example
  void forgetsTheFailureThatLeftTheWindow() {
    assertThat(countAfter(0, 200, 400, 590, 605)).isEqualTo(4);
  }

  @Example
  void anEventLeavesExactlyAtTheEndOfTheWindow() {
    assertThat(countAfter(0, 599)).isEqualTo(2);
    assertThat(countAfter(0, 600)).isEqualTo(1);
  }

  @Example
  void repeatedEventsWithOneKeyCountOnceAtTheirLatestTime() {
    var window = new SlidingWindow<String>(Duration.ofSeconds(LENGTH));
    window.add("a", at(0));
    window.add("b", at(10));
    assertThat(window.add("a", at(500))).isEqualTo(2);
    assertThat(window.count(at(700))).isEqualTo(1);
  }

  @Property
  void agreesWithAScanOfAllEvents(@ForAll("events") List<Tuple2<Integer, String>> events) {
    var window = new SlidingWindow<String>(Duration.ofSeconds(LENGTH));
    int now = 0;
    var seen = new java.util.ArrayList<Tuple2<Integer, String>>();
    for (var event : events) {
      now += event.get1();
      seen.add(Tuple.of(now, event.get2()));
      int border = now - LENGTH;
      long expected =
          seen.stream().filter(e -> e.get1() > border).map(Tuple2::get2).distinct().count();
      assertThat(window.add(event.get2(), at(now))).isEqualTo((int) expected);
    }
  }

  /** Pauses between the events, and the account of each event. */
  @Provide
  Arbitrary<List<Tuple2<Integer, String>>> events() {
    var pause = Arbitraries.integers().between(0, 400);
    var key = Arbitraries.of("a", "b", "c", "d", "e");
    return net.jqwik.api.Combinators.combine(pause, key).as(Tuple::of).list().ofMaxSize(60);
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
