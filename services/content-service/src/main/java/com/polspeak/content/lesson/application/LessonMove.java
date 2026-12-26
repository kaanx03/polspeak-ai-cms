package com.polspeak.content.lesson.application;

import java.util.UUID;

/** The new place of one lesson in the manual order. */
public record LessonMove(UUID id, int position) {}
