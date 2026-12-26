package com.polspeak.common.events;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Passes each event to its handlers and makes sure that a repeated one has no second effect. */
class EventReceiver {

  /** Longer than Kafka keeps events by default (7 days), so no repeat can come later. */
  private static final Duration REMEMBERED = Duration.ofDays(14);

  private static final Logger LOG = LoggerFactory.getLogger(EventReceiver.class);

  private final List<EventHandler> handlers;
  private final JdbcClient db;
  private final TransactionTemplate transaction;
  private final JsonMapper json;
  private final Clock clock;

  EventReceiver(
      List<EventHandler> handlers,
      JdbcClient db,
      TransactionTemplate transaction,
      JsonMapper json,
      Clock clock) {
    this.handlers = handlers;
    this.db = db;
    this.transaction = transaction;
    this.json = json;
    this.clock = clock;
  }

  void receive(String text) {
    EventEnvelope<JsonNode> event = read(json, text);
    var interested = handlers.stream().filter(h -> h.types().contains(event.type())).toList();
    if (interested.isEmpty()) {
      return;
    }
    if (interested.stream().allMatch(EventHandler::inTransaction)) {
      transaction.executeWithoutResult(_ -> {
        if (remember(event.eventId())) {
          interested.forEach(h -> h.handle(event));
        } else {
          LOG.debug("Event {} was already handled", event.eventId());
        }
      });
    } else if (!isKnown(event.eventId())) {
      interested.forEach(h -> h.handle(event));
      remember(event.eventId());
    }
  }

  static EventEnvelope<JsonNode> read(JsonMapper json, String text) {
    EventEnvelope<JsonNode> event = json.readValue(text, new TypeReference<>() {});
    if (event == null || event.eventId() == null || event.type() == null) {
      throw new MalformedEventException();
    }
    return event;
  }

  /** Two copies that receive the same event at once wait for each other here. */
  private boolean remember(UUID id) {
    return db.sql(
                """
                INSERT INTO handled_events (event_id, handled_at) VALUES (?, ?)
                ON CONFLICT DO NOTHING
                """)
            .params(id, Timestamp.from(clock.instant()))
            .update()
        == 1;
  }

  private boolean isKnown(UUID id) {
    return db.sql("SELECT count(*) FROM handled_events WHERE event_id = ?")
            .param(id)
            .query(Long.class)
            .single()
        > 0;
  }

  @Scheduled(fixedDelayString = "1d", initialDelayString = "10m")
  void forgetOldEvents() {
    db.sql("DELETE FROM handled_events WHERE handled_at < ?")
        .param(Timestamp.from(clock.instant().minus(REMEMBERED)))
        .update();
  }
}
