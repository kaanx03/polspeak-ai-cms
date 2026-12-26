package com.polspeak.ai.quality.domain;

import java.util.Optional;

/** One link of the quality gate. */
public interface QualityCheck {

  CheckKind kind();

  /** What is wrong with the draft, if anything. */
  Optional<String> problem(Draft draft);
}
