package com.polspeak.ai.quality.domain;

import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.TextModule;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Chooses what of a lesson shows its level. */
public final class LevelText {

  /** Fewer words say too little about a level. */
  public static final int ENOUGH_WORDS = 50;

  private LevelText() {}

  /** The passages if they are long enough, else all texts with the right answers filled in. */
  public static String of(List<LessonModule> modules) {
    String passages = join(modules.stream().filter(TextModule.class::isInstance).toList());
    return Words.count(passages) >= ENOUGH_WORDS ? passages : join(modules);
  }

  /** The text to judge, or nothing if the lesson has too few words. */
  public static Optional<String> judgeable(List<LessonModule> modules) {
    return Optional.of(of(modules)).filter(t -> Words.count(t) >= ENOUGH_WORDS);
  }

  private static String join(List<LessonModule> modules) {
    return modules.stream().flatMap(m -> m.filledText().stream()).collect(Collectors.joining("\n"));
  }
}
