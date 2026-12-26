package com.polspeak.content.lesson.events;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Payload of {@code lesson.created}, {@code lesson.published} and {@code lesson.updated}. */
@JsonNaming(SnakeCaseStrategy.class)
@JsonInclude(JsonInclude.Include.ALWAYS)
public record LessonEvent(UUID lessonId, UUID ownerId, String title, String level, String status) {}
