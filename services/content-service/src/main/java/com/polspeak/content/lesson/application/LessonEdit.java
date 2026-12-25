package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.module.LessonModule;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A partial change of a lesson. {@code null} keeps the value, except for the topic, where {@code
 * topicSent} says whether {@code null} removes it.
 */
public record LessonEdit(
    int version,
    @Nullable CefrLevel level,
    @Nullable String title,
    @Nullable String description,
    boolean topicSent,
    @Nullable UUID topicId,
    @Nullable List<LessonModule> modules) {}
