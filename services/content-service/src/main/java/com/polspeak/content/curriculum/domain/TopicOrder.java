package com.polspeak.content.curriculum.domain;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;

/**
 * An order in which every topic comes after its prerequisites, and otherwise by level and position.
 * Follows Kahn's algorithm: a queue holds the topics whose prerequisites are all done.
 */
public final class TopicOrder {

  /** What matters about a topic for its place. */
  public record Entry(UUID id, CefrLevel level, int position, Set<UUID> prerequisites) {

    public Entry {
      prerequisites = Set.copyOf(prerequisites);
    }
  }

  /** The id decides between equal places, so that the same curriculum has the same order. */
  private static final Comparator<Entry> BY_PLACE =
      Comparator.comparing(Entry::level).thenComparingInt(Entry::position).thenComparing(Entry::id);

  private final List<Entry> topics;

  private TopicOrder(List<Entry> topics) {
    this.topics = List.copyOf(topics);
  }

  /**
   * Sorts topics. Prerequisites that are not among them are ignored.
   *
   * @throws TopicCircleException if topics need each other in a circle
   */
  public static TopicOrder of(Collection<Entry> entries) {
    Map<UUID, Entry> waiting = new HashMap<>();
    entries.forEach(e -> waiting.put(e.id(), e));
    Map<UUID, Integer> unmet = new HashMap<>();
    Map<UUID, List<Entry>> neededBy = new HashMap<>();
    var ready = new PriorityQueue<>(BY_PLACE);
    for (Entry entry : entries) {
      List<UUID> needs = entry.prerequisites().stream().filter(waiting::containsKey).toList();
      needs.forEach(n -> neededBy.computeIfAbsent(n, _ -> new ArrayList<>()).add(entry));
      unmet.put(entry.id(), needs.size());
      if (needs.isEmpty()) {
        ready.add(entry);
      }
    }
    List<Entry> sorted = new ArrayList<>();
    for (Entry next = ready.poll(); next != null; next = ready.poll()) {
      sorted.add(next);
      waiting.remove(next.id());
      for (Entry follower : neededBy.getOrDefault(next.id(), List.of())) {
        if (unmet.merge(follower.id(), -1, Integer::sum) == 0) {
          ready.add(follower);
        }
      }
    }
    if (!waiting.isEmpty()) {
      throw new TopicCircleException(circle(waiting));
    }
    return new TopicOrder(sorted);
  }

  public List<UUID> ids() {
    return topics.stream().map(Entry::id).toList();
  }

  /** The first topic that is not covered although all its prerequisites are. */
  public Optional<UUID> next(Set<UUID> covered) {
    return topics.stream()
        .filter(t -> !covered.contains(t.id()) && covered.containsAll(t.prerequisites()))
        .map(Entry::id)
        .findFirst();
  }

  /** Every waiting topic has a waiting prerequisite, so following them must lead to a repeat. */
  private static List<UUID> circle(Map<UUID, Entry> waiting) {
    List<UUID> path = new ArrayList<>();
    Entry topic = waiting.values().stream().min(BY_PLACE).orElseThrow();
    while (!path.contains(topic.id())) {
      path.add(topic.id());
      topic =
          topic.prerequisites().stream()
              .flatMap(id -> Optional.ofNullable(waiting.get(id)).stream())
              .max(BY_PLACE)
              .orElseThrow();
    }
    path.add(topic.id());
    return List.copyOf(path.subList(path.indexOf(topic.id()), path.size()));
  }
}
