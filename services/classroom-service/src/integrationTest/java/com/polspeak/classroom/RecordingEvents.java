package com.polspeak.classroom;

import com.polspeak.common.events.EventPublisher;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jspecify.annotations.Nullable;

/** Keeps published events instead of sending them. */
class RecordingEvents implements EventPublisher {

  record Sent(String type, UUID key, @Nullable UUID ownerId, Object payload) {}

  private final List<Sent> sent = new CopyOnWriteArrayList<>();

  @Override
  public void publish(String type, UUID key, @Nullable UUID ownerId, Object payload) {
    sent.add(new Sent(type, key, ownerId, payload));
  }

  /** The types published for one teacher, in order. */
  List<String> typesOf(UUID ownerId) {
    return sent.stream().filter(e -> ownerId.equals(e.ownerId())).map(Sent::type).toList();
  }
}
