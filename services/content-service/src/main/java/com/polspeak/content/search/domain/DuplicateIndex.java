package com.polspeak.content.search.domain;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Finds lessons that nearly repeat a text. Signatures are cut into bands, and lessons with an equal
 * band land in the same bucket (locality-sensitive hashing). Only those are compared exactly. Not
 * safe for several threads.
 */
public final class DuplicateIndex {

  private static final int BANDS = 32;
  private static final int ROWS = 4;
  private static final long SEED = 20_260_115L;

  /** A band of a signature. A collision of the hash only means one comparison more. */
  private record Bucket(int band, int hash) {}

  private record Entry(List<String> words, List<Bucket> buckets) {}

  private final MinHash minHash = MinHash.of(BANDS * ROWS, SEED);
  private final Map<Bucket, Set<UUID>> buckets = new HashMap<>();
  private final Map<UUID, Entry> entries = new HashMap<>();
  private final double limit;

  /**
   * An empty index.
   *
   * @param limit the similarity from which on a text is a near-duplicate
   */
  public DuplicateIndex(double limit) {
    this.limit = limit;
  }

  /** Adds a lesson, or replaces it. */
  public void put(UUID lessonId, List<String> words) {
    remove(lessonId);
    // The words take less memory than their shingles, which are only needed for a comparison.
    var entry =
        new Entry(words.stream().map(String::intern).toList(), bucketsOf(Shingles.of(words)));
    entries.put(lessonId, entry);
    entry.buckets().forEach(b -> buckets.computeIfAbsent(b, _ -> new HashSet<>()).add(lessonId));
  }

  public void remove(UUID lessonId) {
    Entry entry = entries.remove(lessonId);
    if (entry == null) {
      return;
    }
    for (Bucket bucket : entry.buckets()) {
      buckets.computeIfPresent(
          bucket,
          (_, lessons) -> {
            lessons.remove(lessonId);
            return lessons.isEmpty() ? null : lessons;
          });
    }
  }

  /** The near-duplicates of a text, the most similar first. */
  public List<Hit> find(List<String> words) {
    Set<String> shingles = Shingles.of(words);
    return bucketsOf(shingles).stream()
        .flatMap(b -> buckets.getOrDefault(b, Set.of()).stream())
        .distinct()
        .map(id -> new Hit(id, Shingles.similarity(shingles, shinglesOf(id))))
        .filter(hit -> hit.score() >= limit)
        .sorted(Hit.BEST_FIRST)
        .toList();
  }

  private Set<String> shinglesOf(UUID lessonId) {
    Entry entry = entries.get(lessonId);
    return entry == null ? Set.of() : Shingles.of(entry.words());
  }

  private List<Bucket> bucketsOf(Set<String> shingles) {
    if (shingles.isEmpty()) {
      return List.of();
    }
    long[] signature = minHash.signature(shingles);
    return IntStream.range(0, BANDS)
        .mapToObj(band ->
            new Bucket(
                band,
                Arrays.hashCode(Arrays.copyOfRange(signature, band * ROWS, (band + 1) * ROWS))))
        .toList();
  }
}
