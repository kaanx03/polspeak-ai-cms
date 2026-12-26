package com.polspeak.content.lesson.application;

import org.jspecify.annotations.Nullable;

/** A lesson together with the title of its topic. */
public record LessonDetails(LessonSnapshot lesson, @Nullable String topicTitle) {}
