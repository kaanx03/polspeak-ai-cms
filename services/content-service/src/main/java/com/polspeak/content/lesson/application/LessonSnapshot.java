package com.polspeak.content.lesson.application;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.Lesson;
import com.polspeak.content.lesson.domain.LessonOrigin;
import com.polspeak.content.lesson.domain.LessonStatus;
import com.polspeak.content.lesson.domain.module.LessonModule;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The state of a lesson at one moment, safe to hand out and to cache. */
public record LessonSnapshot(
    UUID id,
    UUID ownerId,
    CefrLevel level,
    String title,
    String description,
    @Nullable UUID topicId,
    LessonStatus status,
    LessonOrigin origin,
    int position,
    List<LessonModule> modules,
    int version,
    Instant createdAt,
    Instant updatedAt) {

  public static LessonSnapshot of(Lesson lesson) {
    return new LessonSnapshot(
        lesson.id(),
        lesson.ownerId(),
        lesson.level(),
        lesson.title(),
        lesson.description(),
        lesson.topicId(),
        lesson.status(),
        lesson.origin(),
        lesson.position(),
        lesson.modules(),
        lesson.version(),
        lesson.createdAt(),
        lesson.updatedAt());
  }
}
