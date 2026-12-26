package com.polspeak.ai.quality.domain;

import java.util.Optional;
import java.util.UUID;

/** The lessons a teacher already has, to compare a new one with. */
public interface ExistingLessons {

  /** A lesson that says nearly the same as a text; 1 means that it is the same. */
  record Duplicate(String title, double similarity) {}

  /** The most similar near-duplicate of a text among the lessons of this teacher. */
  Optional<Duplicate> nearDuplicate(UUID ownerId, String text);
}
