package com.polspeak.ai.generation.events;

import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** The event {@code generation.requested}. */
@JsonNaming(SnakeCaseStrategy.class)
public record GenerationRequested(UUID jobId) {}
