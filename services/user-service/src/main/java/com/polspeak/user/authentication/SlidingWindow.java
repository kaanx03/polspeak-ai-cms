package com.polspeak.user.authentication;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

/**
 * Counts events of the last minutes exactly (A9). Repeated events with the same key count once, at
 * their latest time. Adding an event takes O(log n).
 *
 * <p>A fixed window would forget everything at its border and so allow twice the limit around it.
 */
public final class SlidingWindow<K extends Comparable<K>> {

  private record Entry<K>(Instant time, K key) {}

  private final Duration length;
  private final Map<K, Entry<K>> byKey = new HashMap<>();
  private final TreeSet<Entry<K>> byTime =
      new TreeSet<>(Comparator.comparing(Entry<K>::time).thenComparing(Entry::key));

  public SlidingWindow(Duration length) {
    this.length = length;
  }

  /** Adds an event and returns how many lie in the window that ends now. */
  public int add(K key, Instant now) {
    var entry = new Entry<>(now, key);
    Entry<K> previous = byKey.put(key, entry);
    if (previous != null) {
      byTime.remove(previous);
    }
    byTime.add(entry);
    return count(now);
  }

  /** The number of events after {@code now - length}. */
  public int count(Instant now) {
    Instant border = now.minus(length);
    while (!byTime.isEmpty() && !byTime.first().time().isAfter(border)) {
      byKey.remove(byTime.removeFirst().key());
    }
    return byTime.size();
  }
}
