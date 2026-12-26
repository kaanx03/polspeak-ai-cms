package com.polspeak.common.events;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Used without Kafka: an event only appears in the log. */
class LoggingEventPublisher implements EventPublisher {

  private static final Logger LOG = LoggerFactory.getLogger(LoggingEventPublisher.class);

  @Override
  public void publish(String type, UUID key, @Nullable UUID ownerId, Object payload) {
    LOG.info("Event {} for {} is not sent, because events are turned off", type, key);
  }
}
