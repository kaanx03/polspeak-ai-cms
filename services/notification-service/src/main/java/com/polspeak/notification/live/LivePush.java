package com.polspeak.notification.live;

import java.util.UUID;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

/** Sent with live.push, so that the copy which holds the connection can deliver. */
@JsonNaming(SnakeCaseStrategy.class)
record LivePush(UUID userId, String kind, Object body) {}
