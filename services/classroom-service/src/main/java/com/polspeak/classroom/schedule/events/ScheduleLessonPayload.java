package com.polspeak.classroom.schedule.events;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with schedule.lesson-created and schedule.lesson-cancelled. */
@JsonNaming(SnakeCaseStrategy.class)
public record ScheduleLessonPayload(
    UUID scheduledLessonId,
    UUID ownerId,
    List<UUID> learnerUserIds,
    String title,
    LocalDate date,
    String startTime,
    String timeZone,
    boolean weekly) {}
