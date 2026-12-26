package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.LessonStatus;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Which of their lessons a teacher asks for. */
public record LessonQuery(
    @Nullable CefrLevel level,
    @Nullable UUID topicId,
    @Nullable LessonStatus status,
    int page,
    int size) {}
