package com.polspeak.common.events;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/**
 * The common frame around every event.
 *
 * @param type what has happened, for example {@code homework.graded}
 * @param version changes only when a listener would break
 * @param ownerId the teacher the event belongs to, or {@code null}
 */
@JsonNaming(SnakeCaseStrategy.class)
public record EventEnvelope<T>(
    UUID eventId,
    String type,
    int version,
    Instant occurredAt,
    String producer,
    UUID ownerId,
    T payload) {}
