package com.polspeak.ai.generation.events;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonModule;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** The event {@code generation.completed}, from which content-service saves the draft. */
@JsonNaming(SnakeCaseStrategy.class)
public record GenerationCompleted(
    UUID jobId,
    UUID ownerId,
    UUID topicId,
    CefrLevel level,
    String title,
    String description,
    List<LessonModule> modules) {}
