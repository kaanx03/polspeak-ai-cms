package com.polspeak.content.lesson.domain.comparison;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.content.lesson.domain.comparison.MyersDiff.Kind;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;

class MyersDiffTest {

  @Test
  void theExampleOfThePaperNeedsFiveChanges() {
    assertThat(changes(letters("ABCABBA"), letters("CBABAC"))).isEqualTo(5);
  }

  @Test
  void findsOneRemovedAndOneAddedWord() {
    var comparison =
        TextComparison.of(
            "Tom has went to the shop yesterday", "Tom went to the old shop yesterday", 100);

    assertThat(comparison.runs())
        .containsExactly(
            new TextRun(Kind.KEPT, "Tom "),
            new TextRun(Kind.REMOVED, "has "),
            new TextRun(Kind.KEPT, "went to the "),
            new TextRun(Kind.ADDED, "old "),
            new TextRun(Kind.KEPT, "shop yesterday"));
    assertThat(comparison.oldWords()).isEqualTo(7);
    assertThat(comparison.keptWords()).isEqualTo(6);
  }

  @Test
  void aboveTheLimitTheTextCountsAsReplaced() {
    assertThat(MyersDiff.between(letters("ABC"), letters("XYZ"), 5)).isEmpty();
    assertThat(MyersDiff.between(letters("ABC"), letters("XYZ"), 6)).isPresent();

    var comparison = TextComparison.of("one two", "three four", 3);
    assertThat(comparison.runs())
        .containsExactly(
            new TextRun(Kind.REMOVED, "one two"), new TextRun(Kind.ADDED, "three four"));
    assertThat(comparison.keptWords()).isZero();
  }

  @RepeatedTest(1000)
  void theStepsTurnTheOldListIntoTheNewOne(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<String> before = list(random);
    List<String> after = list(random);
    var steps = MyersDiff.between(before, after, 1000).orElseThrow();

    assertThat(
            steps.stream()
                .filter(s -> s.kind() != Kind.REMOVED)
                .map(s ->
                    s.kind() == Kind.KEPT ? before.get(s.oldIndex()) : after.get(s.newIndex())))
        .isEqualTo(after);
    assertThat(
            steps.stream().filter(s -> s.kind() != Kind.ADDED).map(s -> before.get(s.oldIndex())))
        .isEqualTo(before);
  }

  @RepeatedTest(1000)
  void noShorterWayExists(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    List<String> before = list(random);
    List<String> after = list(random);
    assertThat(changes(before, after))
        .isEqualTo(before.size() + after.size() - 2 * longestCommon(before, after))
        .isEqualTo(changes(after, before));
    assertThat(changes(before, before)).isZero();
  }

  private static List<String> list(SplittableRandom random) {
    return random
        .ints(random.nextInt(21), 0, 4)
        .mapToObj("abcd"::charAt)
        .map(String::valueOf)
        .toList();
  }

  private static List<String> letters(String text) {
    return text.chars().mapToObj(Character::toString).toList();
  }

  private static long changes(List<String> before, List<String> after) {
    return MyersDiff.between(before, after, 1000).orElseThrow().stream()
        .filter(s -> s.kind() != Kind.KEPT)
        .count();
  }

  /** The length of the longest common subsequence, with the simple table. */
  private static int longestCommon(List<String> one, List<String> other) {
    int[][] length = new int[one.size() + 1][other.size() + 1];
    for (int i = 1; i <= one.size(); i++) {
      for (int j = 1; j <= other.size(); j++) {
        length[i][j] =
            one.get(i - 1).equals(other.get(j - 1))
                ? length[i - 1][j - 1] + 1
                : Math.max(length[i - 1][j], length[i][j - 1]);
      }
    }
    return length[one.size()][other.size()];
  }
}
