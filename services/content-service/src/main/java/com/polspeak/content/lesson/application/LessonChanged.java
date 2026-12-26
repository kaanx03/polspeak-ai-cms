package com.polspeak.content.lesson.application;

import java.util.UUID;

/** A stored lesson is different now, or gone. */
public record LessonChanged(UUID lessonId) {}
