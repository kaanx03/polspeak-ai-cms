package com.polspeak.notification;

import com.polspeak.common.events.EventPublisher;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jspecify.annotations.Nullable;

/** Keeps published events instead of sending them. */
public class RecordingEvents implements EventPublisher {

  private record Sent(String type, UUID key, Object payload) {}

  private final List<Sent> sent = new CopyOnWriteArrayList<>();

  @Override
  public void publish(String type, UUID key, @Nullable UUID ownerId, Object payload) {
    sent.add(new Sent(type, key, payload));
  }

  /** What was sent with the events of one type under a key. */
  List<Object> payloads(String type, UUID key) {
    return sent.stream()
        .filter(e -> e.type().equals(type) && e.key().equals(key))
        .map(Sent::payload)
        .toList();
  }

  /** How many live pushes were announced under a key. */
  long pushes(UUID key) {
    return sent.stream().filter(e -> e.type().equals("live.push") && e.key().equals(key)).count();
  }
}
