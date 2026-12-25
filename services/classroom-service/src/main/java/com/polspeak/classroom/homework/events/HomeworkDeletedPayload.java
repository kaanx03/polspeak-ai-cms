package com.polspeak.classroom.homework.events;

import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with homework.deleted. */
@JsonNaming(SnakeCaseStrategy.class)
public record HomeworkDeletedPayload(UUID homeworkId, UUID learnerId, UUID ownerId) {}
