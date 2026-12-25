package com.polspeak.classroom.assignment.domain;

import java.util.Optional;
import java.util.UUID;

/** What content-service knows about a lesson. */
public interface LessonContent {

  /** The lesson of this teacher, or nothing if there is none. */
  Optional<Summary> find(UUID lessonId, UUID ownerId);

  /** A lesson as far as assigning needs it. */
  record Summary(UUID id, UUID ownerId, String title, boolean published) {}

  /** The content service did not answer. */
  class UnavailableException extends RuntimeException {
    public UnavailableException(Throwable cause) {
      super(cause);
    }
  }
}
