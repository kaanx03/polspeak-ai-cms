package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;

class DuplicateIndexProperties {

  private static final UUID ONE = new UUID(0, 1);

  @RepeatedTest(1000)
  void aLessonRepeatsItself(RepetitionInfo info) {
    List<String> words = text(new SplittableRandom(info.getCurrentRepetition()));
    var index = new DuplicateIndex(0.6);
    index.put(ONE, words);

    if (words.size() < 3) {
      assertThat(index.find(words)).isEmpty();
    } else {
      assertThat(index.find(words)).containsExactly(new Hit(ONE, 1));
    }
  }

  @RepeatedTest(1000)
  void theOrderOfTheTwoDoesNotMatterAndNoPairIsBelowTheLimit(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<String> one = text(random);
    List<String> other = text(random);
    var index = new DuplicateIndex(0.6);
    index.put(ONE, one);
    var reversed = new DuplicateIndex(0.6);
    reversed.put(ONE, other);

    assertThat(index.find(other)).isEqualTo(reversed.find(one));
    assertThat(index.find(other)).allMatch(hit -> hit.score() >= 0.6);
  }

  /** Random texts with some changed words; the seed is fixed, so the result is always the same. */
  @Test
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

  private static List<String> text(SplittableRandom random) {
    return random
        .ints(random.nextInt(15), 0, 4)
        .mapToObj("abcd"::charAt)
        .map(String::valueOf)
        .toList();
  }
}
