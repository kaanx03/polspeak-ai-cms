package com.polspeak.ai.quality.domain;

import java.util.Optional;

/** Compares nothing: there are no existing lessons to compare with yet. */
public final class AlwaysPassingSimilarityCheck implements SimilarityCheck {

  @Override
  public Optional<String> problem(Draft draft) {
    return Optional.empty();
  }
}
