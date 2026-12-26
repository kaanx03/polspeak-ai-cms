package com.polspeak.notification.message;

import java.util.List;
import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with conversation.cleared. The files are no longer needed. */
@JsonNaming(SnakeCaseStrategy.class)
record ConversationCleared(UUID learnerId, UUID ownerId, List<UUID> fileIds) {}
