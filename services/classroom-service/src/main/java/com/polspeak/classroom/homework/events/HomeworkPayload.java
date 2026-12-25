package com.polspeak.classroom.homework.events;

import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with homework.assigned, homework.submitted, homework.graded and homework.due-soon. */
@JsonNaming(SnakeCaseStrategy.class)
public record HomeworkPayload(
    UUID homeworkId,
    UUID learnerId,
    @Nullable UUID learnerUserId,
    String learnerName,
    UUID ownerId,
    String title,
    @Nullable LocalDate dueDate,
    @Nullable String grade) {}
