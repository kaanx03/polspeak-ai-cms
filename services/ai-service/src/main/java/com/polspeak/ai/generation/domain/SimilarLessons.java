package com.polspeak.ai.generation.domain;

import java.util.List;
import java.util.UUID;

/** The lessons a teacher already has. */
public interface SimilarLessons {

  /**
   * The lessons of this teacher that fit a text best.
   *
   * @throws ContentUnavailableException if they cannot be asked for now
   */
  List<Excerpt> find(UUID ownerId, String text);
}
