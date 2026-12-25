package com.polspeak.classroom.student.events;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with learner.deleted. */
@JsonNaming(SnakeCaseStrategy.class)
public record LearnerDeletedPayload(UUID learnerId, UUID ownerId, @Nullable UUID userId) {}
