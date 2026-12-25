package com.polspeak.content.access.domain;

import jakarta.persistence.Embeddable;
import java.util.UUID;

/** One learner and one lesson. */
@Embeddable
public record LessonAccessId(UUID learnerId, UUID lessonId) {}
