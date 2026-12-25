package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.schedule.domain.LessonPlan;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One date of a lesson, as the reader sees it. */
public record CalendarLesson(
    LessonPlan plan,
    LocalDate date,
    @Nullable String studentName,
    @Nullable String groupName,
    @Nullable String groupColor,
    boolean completed,
    List<UUID> conflicts) {}
