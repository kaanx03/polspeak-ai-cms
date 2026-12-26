package com.polspeak.content.lesson.domain.comparison;

import com.polspeak.content.lesson.domain.module.LessonModule;
import com.polspeak.content.lesson.domain.module.LessonText;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The difference between two states of the blocks of a lesson: first which blocks came, went or
 * moved, then the words of the blocks that are in both.
 *
 * @param oldWords how many words the old state has
 * @param keptWords how many of them are still there; the words of removed blocks are not
 */
public record LessonComparison(List<ModuleChange> changes, int oldWords, int keptWords) {

  /**
   * Compares two states.
   *
   * @param limit from this number of changed words on, a block counts as replaced
   */
  public static LessonComparison of(
      List<LessonModule> before, List<LessonModule> after, int limit) {
    Map<String, LessonModule> old = byId(before);
    Map<String, LessonModule> current = byId(after);
    List<MyersDiff.Step> steps =
        MyersDiff.between(
                before.stream().map(LessonModule::id).toList(),
                after.stream().map(LessonModule::id).toList(),
                Integer.MAX_VALUE)
            .orElseThrow();
    List<ModuleChange> changes = new ArrayList<>();
    int oldWords = 0;
    int keptWords = 0;
    for (MyersDiff.Step step : steps) {
      boolean removed = step.kind() == MyersDiff.Kind.REMOVED;
      LessonModule module = removed ? before.get(step.oldIndex()) : after.get(step.newIndex());
      if (removed && current.containsKey(module.id())) {
        continue; // moved, and reported at its new place
      }
      LessonModule earlier = old.get(module.id());
      var text =
          TextComparison.of(
              earlier == null ? "" : text(earlier), removed ? "" : text(module), limit);
      oldWords += text.oldWords();
      keptWords += text.keptWords();
      if (removed) {
        changes.add(change(module, ModuleChange.Kind.REMOVED, text));
      } else if (earlier == null) {
        changes.add(change(module, ModuleChange.Kind.ADDED, text));
      } else if (step.kind() == MyersDiff.Kind.ADDED) {
        changes.add(change(module, ModuleChange.Kind.MOVED, text));
      } else if (!text.isSame() || !earlier.equals(module)) {
        changes.add(change(module, ModuleChange.Kind.CHANGED, text));
      }
    }
    return new LessonComparison(List.copyOf(changes), oldWords, keptWords);
  }

  /** The share of the old words that is still there, or nothing if there were none. */
  public OptionalDouble keptShare() {
    return oldWords == 0
        ? OptionalDouble.empty()
        : OptionalDouble.of((double) keptWords / oldWords);
  }

  private static ModuleChange change(
      LessonModule module, ModuleChange.Kind kind, TextComparison text) {
    return new ModuleChange(module.id(), module.type(), kind, text.runs());
  }

  private static Map<String, LessonModule> byId(List<LessonModule> modules) {
    return modules.stream()
        .collect(Collectors.toMap(LessonModule::id, Function.identity(), (first, _) -> first));
  }

  private static String text(LessonModule module) {
    return String.join("\n", LessonText.all(module));
  }
}
