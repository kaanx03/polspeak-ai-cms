package com.polspeak.content.search.domain;

import java.util.Comparator;
import java.util.UUID;

/** A lesson that was found, and how well it fits. */
public record Hit(UUID lessonId, double score) {

  /** The best first. The id decides between equal scores, so that the order is always the same. */
  public static final Comparator<Hit> BEST_FIRST =
      Comparator.comparingDouble(Hit::score).reversed().thenComparing(Hit::lessonId);
}
