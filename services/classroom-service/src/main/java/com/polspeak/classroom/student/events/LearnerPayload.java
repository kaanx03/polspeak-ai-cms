package com.polspeak.classroom.student.events;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with learner.created, learner.updated and learner.account-linked. */
@JsonNaming(SnakeCaseStrategy.class)
public record LearnerPayload(
    UUID learnerId, UUID ownerId, @Nullable UUID userId, String displayName) {}
