package com.polspeak.classroom.assignment.events;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with lesson.assigned and lesson.unassigned. */
@JsonNaming(SnakeCaseStrategy.class)
public record AssignmentPayload(
    UUID lessonId,
    String lessonTitle,
    UUID learnerId,
    @Nullable UUID learnerUserId,
    UUID ownerId) {}
