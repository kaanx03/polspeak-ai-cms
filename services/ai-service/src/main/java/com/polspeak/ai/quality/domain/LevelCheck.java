package com.polspeak.ai.quality.domain;

import java.util.Locale;
import java.util.Optional;

/** The estimated level must be close to the requested one. Short lessons are not judged. */
public final class LevelCheck implements QualityCheck {

  private final LevelEstimator estimator;
  private final double tolerance;
  private final double maxUnlisted;

  public LevelCheck(LevelEstimator estimator, double tolerance, double maxUnlisted) {
    this.estimator = estimator;
    this.tolerance = tolerance;
    this.maxUnlisted = maxUnlisted;
  }

  @Override
  public CheckKind kind() {
    return CheckKind.LEVEL;
  }

  @Override
  public Optional<String> problem(Draft draft) {
    return LevelText.judgeable(draft.modules())
        .flatMap(estimator::estimate)
        .flatMap(estimate -> {
          if (estimate.unlistedShare() > maxUnlisted) {
            return Optional.of("Too many words are not in the word lists.");
          }
          // The highest and the lowest level have no end, so a text can be far from their middle.
          if (estimate.level() == draft.level()
              || Math.abs(estimate.score() - draft.level().rank()) <= tolerance) {
            return Optional.empty();
          }
          return Optional.of(
              String.format(
                  Locale.ROOT,
                  "The text reads as %s, but %s was requested.",
                  estimate.level(),
                  draft.level()));
        });
  }
}
