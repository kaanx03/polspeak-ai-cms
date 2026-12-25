package com.polspeak.ai.module.domain;

import java.util.Locale;

/** The kinds of module that can be generated. */
public enum ModuleType {
  SECTION,
  TEXT,
  FILL_IN_BLANK,
  INLINE_CHOICE,
  QUIZ,
  TRUE_FALSE,
  MATCHING,
  VOCABULARY;

  /** The name used in requests and lessons. */
  public String key() {
    return name().toLowerCase(Locale.ROOT);
  }
}
