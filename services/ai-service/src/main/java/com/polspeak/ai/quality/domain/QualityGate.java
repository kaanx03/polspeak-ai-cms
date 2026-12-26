package com.polspeak.ai.quality.domain;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** Runs the checks one after another and stops at the first failure. */
public final class QualityGate {

  private final List<QualityCheck> checks;

  public QualityGate(List<QualityCheck> checks) {
    this.checks = List.copyOf(checks);
  }

  /**
   * Checks a draft.
   *
   * @param onStart told about each check before it runs
   */
  public Optional<Rejection> check(Draft draft, Consumer<CheckKind> onStart) {
    for (QualityCheck check : checks) {
      onStart.accept(check.kind());
      Optional<String> problem = check.problem(draft);
      if (problem.isPresent()) {
        return Optional.of(new Rejection(check.kind(), problem.get()));
      }
    }
    return Optional.empty();
  }
}
