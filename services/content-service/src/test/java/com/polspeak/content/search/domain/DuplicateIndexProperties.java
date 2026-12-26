package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.stream.IntStream;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.Example;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class DuplicateIndexProperties {

  private static final UUID ONE = new UUID(0, 1);

  @Property(tries = 300)
  void aLessonRepeatsItself(@ForAll("texts") List<String> words) {
    var index = new DuplicateIndex(0.6);
    index.put(ONE, words);

    if (words.size() < 3) {
      assertThat(index.find(words)).isEmpty();
    } else {
      assertThat(index.find(words)).containsExactly(new Hit(ONE, 1));
    }
  }

  @Property(tries = 300)
  void theOrderOfTheTwoDoesNotMatterAndNoPairIsBelowTheLimit(
      @ForAll("texts") List<String> one, @ForAll("texts") List<String> other) {
    var index = new DuplicateIndex(0.6);
    index.put(ONE, one);
    var reversed = new DuplicateIndex(0.6);
    reversed.put(ONE, other);

    assertThat(index.find(other)).isEqualTo(reversed.find(one));
    assertThat(index.find(other)).allMatch(hit -> hit.score() >= 0.6);
  }

  /** Random texts with some changed words; the seed is fixed, so the result is always the same. */
  @Example
  void findsNearlyAllSimilarPairs() {
    var random = new Random(7);
    int similar = 0;
    int found = 0;
    while (similar < 2000) {
      List<String> text =
          IntStream.range(0, 40 + random.nextInt(80))
              .mapToObj(_ -> "w" + random.nextInt(500))
              .toList();
      List<String> changed = new ArrayList<>(text);
      for (int i = random.nextInt(6); i > 0; i--) {
        changed.set(random.nextInt(changed.size()), "other" + i);
      }
      if (Shingles.similarity(Shingles.of(text), Shingles.of(changed)) >= 0.7) {
        similar++;
        var index = new DuplicateIndex(0.6);
        index.put(ONE, text);
        found += index.find(changed).size();
      }
    }

    assertThat((double) found / similar).isGreaterThanOrEqualTo(0.99);
  }

  @Provide
  Arbitrary<List<String>> texts() {
    return Arbitraries.of("a", "b", "c", "d").list().ofMaxSize(14);
  }
}
