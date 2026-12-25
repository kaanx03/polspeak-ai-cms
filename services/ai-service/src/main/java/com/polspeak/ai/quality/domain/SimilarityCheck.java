package com.polspeak.ai.quality.domain;

/** Rejects a lesson that nearly repeats an existing one. */
public interface SimilarityCheck extends QualityCheck {

  @Override
  default CheckKind kind() {
    return CheckKind.SIMILARITY;
  }
}
