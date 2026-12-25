package com.polspeak.classroom.schedule.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Finds overlapping time spans with a sweep line: all starts and ends are sorted by time, and a
 * start conflicts with every span that is still open. At the same moment ends come before starts, so
 * spans that only touch do not conflict. O(n log n + number of conflicts).
 */
public final class ConflictDetector {

  private ConflictDetector() {}

  /** Something that takes place from a start up to, but not including, an end. */
  public record Span<T>(T item, Instant start, Instant end) {
    public Span {
      if (!end.isAfter(start)) {
        throw new InvalidScheduleException("A lesson has to end after it starts.");
      }
    }
  }

  /** Two overlapping items, the one that started earlier first. */
  public record Conflict<T>(T first, T second) {}

  private record Edge(Instant time, boolean starts, int span) {}

  public static <T> List<Conflict<T>> find(List<Span<T>> spans) {
    var edges = new ArrayList<Edge>(spans.size() * 2);
    for (int i = 0; i < spans.size(); i++) {
      edges.add(new Edge(spans.get(i).start(), true, i));
      edges.add(new Edge(spans.get(i).end(), false, i));
    }
    edges.sort(Comparator.comparing(Edge::time).thenComparing(Edge::starts));

    var open = new LinkedHashSet<Integer>();
    var conflicts = new ArrayList<Conflict<T>>();
    for (Edge edge : edges) {
      if (edge.starts()) {
        for (int other : open) {
          conflicts.add(new Conflict<>(spans.get(other).item(), spans.get(edge.span()).item()));
        }
        open.add(edge.span());
      } else {
        open.remove(edge.span());
      }
    }
    return conflicts;
  }
}
