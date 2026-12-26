package com.polspeak.user.account;

import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with user.registered. It holds no name or address, because events are kept for a while. */
@JsonNaming(SnakeCaseStrategy.class)
record UserRegistered(UUID userId, UserRole role) {}
