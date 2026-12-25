package com.polspeak.notification.live;

import com.polspeak.common.events.EventPublisher;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** Announces something new to the open browsers of one user. */
@Component
public class LiveDelivery {

  private final EventPublisher events;

  LiveDelivery(EventPublisher events) {
    this.events = events;
  }

  /**
   * Has to be called in the transaction that stores the item. It is sent after the commit.
   *
   * @param key items with the same key keep their order
   */
  public void push(UUID userId, UUID key, @Nullable UUID ownerId, String kind, Object body) {
    events.publish("live.push", key, ownerId, new LivePush(userId, kind, body));
  }
}
