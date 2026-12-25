package com.polspeak.notification.message;

import java.util.UUID;

record UnreadOfStudent(UUID learnerId, long count) {}
