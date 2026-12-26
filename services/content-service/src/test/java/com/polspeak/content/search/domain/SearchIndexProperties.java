package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

class SearchIndexProperties {

  /** "a" is also a term of the lessons. */
  private static final List<String> STOP_WORDS = List.of("a", "The", "of", "and", "IS", "to");

  @RepeatedTest(1000)
  void theHeapGivesTheSameAsSortingEverything(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<List<String>> lessons = lessons(random);
    List<String> query = words(random);
    int limit = random.nextInt(16);
    var index = indexOf(lessons, order(lessons.size()));

    var sorted =
        index.scores(query).entrySet().stream()
            .map(e -> new Hit(e.getKey(), e.getValue()))
            .sorted(Hit.BEST_FIRST)
            .limit(limit)
            .toList();

    assertThat(index.search(query, limit)).isEqualTo(sorted);
  }

  @RepeatedTest(1000)
  void removingALessonLeavesNoTrace(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<List<String>> lessons = lessons(random);
    List<String> added = words(random);
    List<String> query = words(random);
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

  @RepeatedTest(1000)
  void theOrderOfUpdatesDoesNotMatter(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<List<String>> lessons = lessons(random);
    List<String> query = words(random);
    var order = order(lessons.size());
    var shuffled = new ArrayList<>(order);
    Collections.shuffle(shuffled, random);

    var index = indexOf(lessons, order);
    var other = new SearchIndex(Ranking.DEFAULT);
    order.forEach(i -> other.put(new UUID(0, i), List.of("old"), query));
    shuffled.forEach(i -> other.put(new UUID(0, i), List.of(), lessons.get(i)));

    assertThat(other.postings()).isEqualTo(index.postings());
    assertThat(other.search(query, 100)).isEqualTo(index.search(query, 100));
  }

  @RepeatedTest(1000)
  void aQueryOfStopWordsFindsNothing(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<List<String>> lessons = lessons(random);
    var index = indexOf(lessons, order(lessons.size()));
    String query =
        random
            .ints(random.nextInt(6), 0, STOP_WORDS.size())
            .mapToObj(STOP_WORDS::get)
            .collect(Collectors.joining(" "));

    assertThat(index.search(Words.terms(query), 10)).isEmpty();
  }

  private static List<String> words(SplittableRandom random) {
    return random
        .ints(random.nextInt(13), 0, 7)
        .mapToObj("abcdefg"::charAt)
        .map(String::valueOf)
        .toList();
  }

  private static List<List<String>> lessons(SplittableRandom random) {
    return Stream.generate(() -> words(random)).limit(random.nextInt(13)).toList();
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
