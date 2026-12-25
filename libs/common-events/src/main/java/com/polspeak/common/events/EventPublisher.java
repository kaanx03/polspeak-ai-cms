package com.polspeak.common.events;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Announces that something has happened. */
public interface EventPublisher {

  /**
   * Saves an event in the current transaction. It is sent after the transaction has succeeded.
   *
   * @param type what has happened, for example {@code homework.graded}
   * @param key events with the same key keep their order
   * @param ownerId the teacher the event belongs to
   * @param payload written with field names in snake case
   */
  void publish(String type, UUID key, @Nullable UUID ownerId, Object payload);
}
