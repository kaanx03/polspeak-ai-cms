package com.polspeak.ai.budget.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.PriorityQueue;

/** Accepts at most a number of events in any stretch of time of a fixed length. */
public final class SlidingWindow {

  private final int limit;
  private final Duration window;
  private final PriorityQueue<Instant> events = new PriorityQueue<>();

  public SlidingWindow(int limit, Duration window) {
    this.limit = limit;
    this.window = window;
  }

  /** Counts the event and returns zero, or returns how long until one can be accepted. */
  public Duration tryAdd(Instant now) {
    Instant start = now.minus(window);
    while (!events.isEmpty() && !events.peek().isAfter(start)) {
      events.poll();
    }
    Instant oldest = events.peek();
    if (events.size() >= limit && oldest != null) {
      return Duration.between(start, oldest);
    }
    events.add(now);
    return Duration.ZERO;
  }
}
