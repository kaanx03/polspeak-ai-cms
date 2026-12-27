package com.polspeak.common.events;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * Transactional outbox. An event is saved in the transaction of the change it belongs to, and a
 * background task sends it. So a change is never saved without its event, or the other way round.
 */
class Outbox implements EventPublisher {

  private static final Logger LOG = LoggerFactory.getLogger(Outbox.class);
  private static final int BATCH = 100;
  private static final long SEND_TIMEOUT_SECONDS = 15;

  private final JdbcClient db;
  private final TransactionTemplate transaction;
  private final KafkaTemplate<String, String> kafka;
  private final JsonMapper json;
  private final Clock clock;
  private final String producer;
  private final String topic;

  private final EventTrace trace;

  Outbox(
      JdbcClient db,
      TransactionTemplate transaction,
      KafkaTemplate<String, String> kafka,
      JsonMapper json,
      Clock clock,
      String producer,
      String topic,
      EventTrace trace) {
    this.db = db;
    this.transaction = transaction;
    this.kafka = kafka;
    this.json = json;
    this.clock = clock;
    this.producer = producer;
    this.topic = topic;
    this.trace = trace;
  }

  @Override
  public void publish(String type, UUID key, @Nullable UUID ownerId, Object payload) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("An event has to be published in a transaction");
    }
    var event =
        new EventEnvelope<>(
            UUID.randomUUID(), type, 1, clock.instant(), producer, ownerId, payload);
    db.sql("INSERT INTO outbox_events (event_key, envelope, trace_parent) VALUES (?, ?, ?)")
        .params(key.toString(), json.writeValueAsString(event), trace.current())
        .update();
  }

  private record Waiting(
      long position, String key, String envelope, @Nullable String traceParent) {}

  /** Sends waiting events in order. While Kafka is down they stay in the table. */
  @Scheduled(fixedDelayString = "${polspeak.events.send-interval:500ms}")
  void send() {
    int sent;
    do {
      Integer count = transaction.execute(_ -> sendBatch());
      sent = count == null ? 0 : count;
    } while (sent == BATCH);
  }

  private int sendBatch() {
    // Only one copy sends at a time. Otherwise two copies could mix up the order.
    boolean mine =
        db.sql("SELECT pg_try_advisory_xact_lock(hashtext(current_schema() || '.outbox'))")
            .query(Boolean.class)
            .single();
    if (!mine) {
      return 0;
    }
    List<Waiting> waiting =
        db.sql(
                """
                SELECT position, event_key AS key, envelope, trace_parent AS traceParent
                FROM outbox_events ORDER BY position LIMIT ?
                """)
            .param(BATCH)
            .query(Waiting.class)
            .list();
    int sent = 0;
    for (Waiting event : waiting) {
      if (!trace.continuing(event.traceParent(), () -> deliver(event))) {
        break; // a later event must not overtake this one
      }
      db.sql("DELETE FROM outbox_events WHERE position = ?").param(event.position()).update();
      sent++;
    }
    return sent;
  }

  private boolean deliver(Waiting event) {
    try {
      kafka.send(topic, event.key(), event.envelope()).get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
      return true;
    } catch (ExecutionException | TimeoutException | KafkaException e) {
      LOG.warn("Kafka is not available, events wait in the outbox: {}", e.getMessage());
      return false;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return false;
    }
  }
}
