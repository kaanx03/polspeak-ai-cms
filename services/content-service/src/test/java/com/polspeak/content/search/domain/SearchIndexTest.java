package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearchIndexTest {

  private static final UUID ONE = new UUID(0, 1);
  private static final UUID TWO = new UUID(0, 2);
  private static final UUID THREE = new UUID(0, 3);

  private final SearchIndex index = new SearchIndex(new Ranking(1.2, 0.75, 1));

  @BeforeEach
  void fill() {
    index.put(ONE, List.of(), List.of("present", "perfect", "travel", "story", "travel"));
    index.put(TWO, List.of(), List.of("travel", "quiz"));
    index.put(THREE, List.of(), List.of("food", "story", "quiz", "food", "recipe", "perfect"));
  }

  @Test
  void ranksByRarityFrequencyAndLength() {
    var hits = index.search(List.of("travel", "perfect"), 10);

    assertThat(hits).extracting(Hit::lessonId).containsExactly(ONE, TWO, THREE);
    assertThat(hits.get(0).score()).isCloseTo(1.0616, within(0.0001));
    assertThat(hits.get(1).score()).isCloseTo(0.6028, within(0.0001));
    assertThat(hits.get(2).score()).isCloseTo(0.4061, within(0.0001));
  }

  @Test
  void returnsNoMoreThanAsked() {
    assertThat(index.search(List.of("travel", "perfect"), 2))
        .extracting(Hit::lessonId)
        .containsExactly(ONE, TWO);
  }

  @Test
  void findsNothingWithoutTermsOrWithUnknownOnes() {
    assertThat(index.search(List.of(), 10)).isEmpty();
    assertThat(index.search(Words.terms("the and of"), 10)).isEmpty();
    assertThat(index.search(List.of("grammar"), 10)).isEmpty();
  }

  @Test
  void aWordInTheTitleCountsMore() {
    var weighted = new SearchIndex(Ranking.DEFAULT);
    weighted.put(ONE, List.of("food"), List.of("travel", "story", "quiz"));
    weighted.put(TWO, List.of("travel"), List.of("food", "story", "quiz"));

    assertThat(weighted.search(List.of("travel"), 10))
        .extracting(Hit::lessonId)
        .containsExactly(TWO, ONE);
  }

  @Test
  void aReplacedLessonIsNoLongerFoundByItsOldWords() {
    index.put(TWO, List.of(), List.of("grammar"));

    assertThat(index.search(List.of("travel"), 10)).extracting(Hit::lessonId).containsExactly(ONE);
    assertThat(index.search(List.of("grammar"), 10)).extracting(Hit::lessonId).containsExactly(TWO);
  }
}
