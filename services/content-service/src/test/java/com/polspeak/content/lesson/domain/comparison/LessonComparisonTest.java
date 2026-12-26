package com.polspeak.content.lesson.domain.comparison;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.polspeak.content.lesson.domain.comparison.ModuleChange.Kind;
import com.polspeak.content.lesson.domain.module.LessonModule;
import com.polspeak.content.lesson.domain.module.QuizModule;
import com.polspeak.content.lesson.domain.module.TextModule;
import java.util.List;
import org.junit.jupiter.api.Test;

class LessonComparisonTest {

  private static final TextModule A = text("a", "one two three");
  private static final TextModule B = text("b", "four five");
  private static final TextModule C = text("c", "six");
  private static final TextModule X = text("x", "seven");

  @Test
  void reportsAddedRemovedMovedAndChangedBlocks() {
    var comparison =
        compare(List.of(A, X, B, C), List.of(C, text("a", "one three"), X, text("d", "new")));

    assertThat(comparison.changes())
        .extracting(ModuleChange::moduleId, ModuleChange::kind)
        .containsExactlyInAnyOrder(
            tuple("b", Kind.REMOVED),
            tuple("c", Kind.MOVED),
            tuple("a", Kind.CHANGED),
            tuple("d", Kind.ADDED));
    assertThat(comparison.oldWords()).isEqualTo(7);
    assertThat(comparison.keptWords()).isEqualTo(4);
    assertThat(comparison.keptShare()).hasValue(4.0 / 7);
  }

  @Test
  void theSameLessonHasNoChanges() {
    var comparison = compare(List.of(A, B), List.of(A, B));

    assertThat(comparison.changes()).isEmpty();
    assertThat(comparison.keptShare()).hasValue(1);
    assertThat(compare(List.of(), List.of(A)).keptShare()).isEmpty();
  }

  @Test
  void anotherCorrectAnswerIsAChangeEvenWithTheSameWords() {
    assertThat(compare(List.of(quiz(true)), List.of(quiz(false))).changes())
        .extracting(ModuleChange::kind)
        .containsExactly(Kind.CHANGED);
  }

  private static LessonComparison compare(List<LessonModule> before, List<LessonModule> after) {
    return LessonComparison.of(before, after, 2000);
  }

  private static TextModule text(String id, String text) {
    return new TextModule(id, text, null);
  }

  private static QuizModule quiz(boolean first) {
    return new QuizModule(
        "q",
        "Which?",
        List.of(new QuizModule.Option("1", "x", first), new QuizModule.Option("2", "y", !first)),
        null,
        null,
        null,
        null);
  }
}
