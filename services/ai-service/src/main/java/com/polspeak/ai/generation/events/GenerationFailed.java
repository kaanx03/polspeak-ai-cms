package com.polspeak.ai.generation.events;

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** The event {@code generation.failed}. */
@JsonNaming(SnakeCaseStrategy.class)
public record GenerationFailed(
    UUID jobId, UUID ownerId, @Nullable String topicTitle, String reason) {}
