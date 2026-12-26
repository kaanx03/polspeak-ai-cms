package com.polspeak.content.lesson.domain.comparison;

import com.polspeak.content.search.domain.Words;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The words that changed between two texts. Punctuation and capital letters do not count as a
 * change.
 *
 * @param oldWords how many words the old text has
 * @param keptWords how many of them are still there
 */
public record TextComparison(List<TextRun> runs, int oldWords, int keptWords) {

  /** Compares two texts; above {@code limit} changes the text counts as replaced. */
  public static TextComparison of(String before, String after, int limit) {
    List<Words.Piece> old = Words.pieces(before);
    List<Words.Piece> current = Words.pieces(after);
    Optional<List<MyersDiff.Step>> steps =
        MyersDiff.between(
            old.stream().map(Words.Piece::word).toList(),
            current.stream().map(Words.Piece::word).toList(),
            limit);
    if (steps.isEmpty()) {
      // Too different for a useful comparison word by word
      return new TextComparison(
          List.of(
              new TextRun(MyersDiff.Kind.REMOVED, before),
              new TextRun(MyersDiff.Kind.ADDED, after)),
          old.size(),
          0);
    }
    List<TextRun> runs = new ArrayList<>();
    int kept = 0;
    for (MyersDiff.Step step : steps.get()) {
      kept += step.kind() == MyersDiff.Kind.KEPT ? 1 : 0;
      String shown =
          step.kind() == MyersDiff.Kind.REMOVED
              ? old.get(step.oldIndex()).shown()
              : current.get(step.newIndex()).shown();
      if (!runs.isEmpty() && runs.getLast().kind() == step.kind()) {
        runs.set(runs.size() - 1, new TextRun(step.kind(), runs.getLast().text() + shown));
      } else {
        runs.add(new TextRun(step.kind(), shown));
      }
    }
    return new TextComparison(List.copyOf(runs), old.size(), kept);
  }

  boolean isSame() {
    return runs.stream().allMatch(run -> run.kind() == MyersDiff.Kind.KEPT);
  }
}
