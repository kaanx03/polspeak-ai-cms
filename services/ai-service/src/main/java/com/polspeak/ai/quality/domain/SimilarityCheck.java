package com.polspeak.ai.quality.domain;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/** Rejects a lesson that nearly repeats an existing one. */
public final class SimilarityCheck implements QualityCheck {

  private final ExistingLessons lessons;

  public SimilarityCheck(ExistingLessons lessons) {
    this.lessons = lessons;
  }

  @Override
  public CheckKind kind() {
    return CheckKind.SIMILARITY;
  }

  @Override
  public Optional<String> problem(Draft draft) {
    if (draft.ownerId() == null) {
      return Optional.empty();
    }
    String text =
        draft.modules().stream()
            .flatMap(m -> m.filledText().stream())
            .collect(Collectors.joining("\n"));
    return lessons
        .nearDuplicate(draft.ownerId(), text)
        .map(found ->
            String.format(
                Locale.ROOT,
                "The lesson nearly repeats \"%s\" (%.0f%% the same).",
                found.title(),
                found.similarity() * 100));
  }
}
