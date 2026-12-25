package com.polspeak.content;

import com.polspeak.common.events.EventPublisher;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jspecify.annotations.Nullable;

/** Remembers the published events. */
class RecordedEvents implements EventPublisher {

  record Event(String type, UUID key, @Nullable UUID ownerId, Object payload) {}

  private final List<Event> events = new CopyOnWriteArrayList<>();

  @Override
  public void publish(String type, UUID key, @Nullable UUID ownerId, Object payload) {
    events.add(new Event(type, key, ownerId, payload));
  }

  List<String> typesFor(UUID key) {
    return events.stream().filter(e -> e.key().equals(key)).map(Event::type).toList();
  }
}
