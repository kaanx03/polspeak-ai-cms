package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DuplicateIndexTest {

  private static final UUID ONE = new UUID(0, 1);

  @Test
  void comparesThreeWordSequences() {
    var rome = Shingles.of(Words.of("She has lived in Rome since 2019"));
    var paris = Shingles.of(Words.of("She has lived in Paris since 2019"));

    assertThat(rome).hasSize(5);
    assertThat(paris).hasSize(5);
    assertThat(Shingles.similarity(rome, paris)).isEqualTo(0.25);
  }

  @Test
  void signaturesEstimateTheSimilarity() {
    var minHash =
        new MinHash(
            List.of(
                new MinHash.Function(1, 1),
                new MinHash.Function(3, 1),
                new MinHash.Function(5, 2),
                new MinHash.Function(7, 3)),
            11);

    long[] one = minHash.signature(new long[] {1, 2, 3, 5});
    long[] other = minHash.signature(new long[] {1, 2, 3, 7});

    assertThat(one).containsExactly(2, 4, 1, 2);
    assertThat(other).containsExactly(2, 0, 1, 2);
    assertThat(MinHash.estimate(one, other)).isEqualTo(0.75);
    assertThat(Shingles.similarity(Set.of(1, 2, 3, 5), Set.of(1, 2, 3, 7))).isEqualTo(0.6);
  }

  @Test
  void findsALessonWithOneChangedWord() {
    var index = new DuplicateIndex(0.6);
    index.put(
        ONE,
        Words.of(
            "Last summer we went to the sea. We swam every day and ate fish in a small harbour."));

    assertThat(
            index.find(
                Words.of(
                    "Last summer we went to the sea. We swam every day and ate fish in a big"
                        + " harbour.")))
        .extracting(Hit::lessonId)
        .containsExactly(ONE);
    assertThat(index.find(Words.of("Last summer we went to the mountains by train."))).isEmpty();
  }

  @Test
  void aVeryShortTextIsNeverADuplicate() {
    var index = new DuplicateIndex(0.6);
    index.put(ONE, List.of("hello", "there"));

    assertThat(index.find(List.of("hello", "there"))).isEmpty();
  }

  @Test
  void aRemovedLessonIsNoLongerFound() {
    var index = new DuplicateIndex(0.6);
    List<String> words = Words.of("One two three four");
    index.put(ONE, words);
    index.remove(ONE);

    assertThat(index.find(words)).isEmpty();
  }
}
