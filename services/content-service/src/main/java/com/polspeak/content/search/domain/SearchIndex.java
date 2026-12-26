package com.polspeak.content.search.domain;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.UUID;

/**
 * An inverted index with BM25 ranking: for each term, the lessons that contain it. A search looks
 * only at the lessons of the searched terms. Not safe for several threads.
 */
public final class SearchIndex {

  /** What is needed to remove a lesson without looking at the whole index. */
  private record Entry(Map<String, Integer> frequencies, int length) {}

  private final Ranking ranking;
  private final Map<String, Map<UUID, Integer>> postings = new HashMap<>();
  private final Map<UUID, Entry> entries = new HashMap<>();
  private long totalLength;

  public SearchIndex(Ranking ranking) {
    this.ranking = ranking;
  }

  /** Adds a lesson, or replaces it. */
  public void put(UUID lessonId, List<String> titleTerms, List<String> textTerms) {
    remove(lessonId);
    Map<String, Integer> frequencies = new HashMap<>();
    titleTerms.forEach(t -> frequencies.merge(t, ranking.titleWeight(), Integer::sum));
    textTerms.forEach(t -> frequencies.merge(t, 1, Integer::sum));
    int length = titleTerms.size() * ranking.titleWeight() + textTerms.size();
    frequencies.forEach(
        (term, count) -> postings.computeIfAbsent(term, _ -> new HashMap<>()).put(lessonId, count));
    entries.put(lessonId, new Entry(frequencies, length));
    totalLength += length;
  }

  public void remove(UUID lessonId) {
    Entry entry = entries.remove(lessonId);
    if (entry == null) {
      return;
    }
    totalLength -= entry.length();
    for (String term : entry.frequencies().keySet()) {
      postings.computeIfPresent(
          term,
          (_, lessons) -> {
            lessons.remove(lessonId);
            return lessons.isEmpty() ? null : lessons;
          });
    }
  }

  /** The best lessons for these terms, at most {@code limit}. */
  public List<Hit> search(Collection<String> terms, int limit) {
    return best(scores(terms), limit);
  }

  Map<UUID, Double> scores(Collection<String> terms) {
    Map<UUID, Double> scores = new HashMap<>();
    double averageLength = (double) totalLength / Math.max(1, entries.size());
    for (String term : new LinkedHashSet<>(terms)) {
      Map<UUID, Integer> lessons = postings.getOrDefault(term, Map.of());
      double rarity =
          Math.log(1 + (entries.size() - lessons.size() + 0.5) / (lessons.size() + 0.5));
      lessons.forEach((id, count) -> {
        double length = entryOf(id).length() / averageLength;
        double held = ranking.k1() * (1 - ranking.b() + ranking.b() * length);
        scores.merge(id, rarity * count * (ranking.k1() + 1) / (count + held), Double::sum);
      });
    }
    return scores;
  }

  private Entry entryOf(UUID lessonId) {
    Entry entry = entries.get(lessonId);
    if (entry == null) {
      throw new IllegalStateException("The index names a lesson it does not know.");
    }
    return entry;
  }

  /** Keeps the best hits in a heap with the weakest on top, instead of sorting all of them. */
  private static List<Hit> best(Map<UUID, Double> scores, int limit) {
    var heap = new PriorityQueue<Hit>(Hit.BEST_FIRST.reversed());
    scores.forEach((id, score) -> {
      heap.add(new Hit(id, score));
      if (heap.size() > limit) {
        heap.poll();
      }
    });
    return heap.stream().sorted(Hit.BEST_FIRST).toList();
  }

  /** The content for comparisons in tests. */
  Map<String, Map<UUID, Integer>> postings() {
    return postings;
  }

  int size() {
    return entries.size();
  }
}
