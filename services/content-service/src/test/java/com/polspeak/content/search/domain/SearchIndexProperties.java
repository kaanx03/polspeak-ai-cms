package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.IntStream;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;

class SearchIndexProperties {

  @Property(tries = 300)
  void theHeapGivesTheSameAsSortingEverything(
      @ForAll("texts") List<List<String>> lessons,
      @ForAll("words") List<String> query,
      @ForAll @IntRange(min = 0, max = 15) int limit) {
    var index = indexOf(lessons, order(lessons.size()));

    var sorted =
        index.scores(query).entrySet().stream()
            .map(e -> new Hit(e.getKey(), e.getValue()))
            .sorted(Hit.BEST_FIRST)
            .limit(limit)
            .toList();

    assertThat(index.search(query, limit)).isEqualTo(sorted);
  }

  @Property(tries = 300)
  void removingALessonLeavesNoTrace(
      @ForAll("texts") List<List<String>> lessons,
      @ForAll("words") List<String> added,
      @ForAll("words") List<String> query) {
    var index = indexOf(lessons, order(lessons.size()));
    var before = Map.copyOf(index.scores(query));
    int terms = index.postings().size();
    UUID id = new UUID(1, 0);

    index.put(id, added, added);
    index.remove(id);

    assertThat(index.scores(query)).isEqualTo(before);
    assertThat(index.postings()).hasSize(terms);
    assertThat(index.size()).isEqualTo(lessons.size());
  }

  @Property(tries = 300)
  void theOrderOfUpdatesDoesNotMatter(
      @ForAll("texts") List<List<String>> lessons,
      @ForAll("words") List<String> query,
      @ForAll long seed) {
    var order = order(lessons.size());
    var shuffled = new ArrayList<>(order);
    Collections.shuffle(shuffled, new Random(seed));

    var index = indexOf(lessons, order);
    var other = new SearchIndex(Ranking.DEFAULT);
    order.forEach(i -> other.put(new UUID(0, i), List.of("old"), query));
    shuffled.forEach(i -> other.put(new UUID(0, i), List.of(), lessons.get(i)));

    assertThat(other.postings()).isEqualTo(index.postings());
    assertThat(other.search(query, 100)).isEqualTo(index.search(query, 100));
  }

  @Provide
  Arbitrary<List<String>> words() {
    return Arbitraries.of("a", "b", "c", "d", "e", "f", "g").list().ofMaxSize(12);
  }

  @Provide
  Arbitrary<List<List<String>>> texts() {
    return words().list().ofMaxSize(12);
  }

  private static List<Integer> order(int size) {
    return IntStream.range(0, size).boxed().toList();
  }

  private static SearchIndex indexOf(List<List<String>> lessons, List<Integer> order) {
    var index = new SearchIndex(Ranking.DEFAULT);
    order.forEach(i -> index.put(new UUID(0, i), List.of(), lessons.get(i)));
    return index;
  }
}
