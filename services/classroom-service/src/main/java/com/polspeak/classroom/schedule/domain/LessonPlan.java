package com.polspeak.classroom.schedule.domain;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A lesson of the schedule, whether entered by hand or derived from a profile. */
public record LessonPlan(
    UUID id,
    Attendee attendee,
    String title,
    @Nullable String notes,
    WeeklyRecurrence times,
    LessonType type,
    Repeat repeat,
    LessonSource source,
    Instant createdAt,
    Instant updatedAt) {}
