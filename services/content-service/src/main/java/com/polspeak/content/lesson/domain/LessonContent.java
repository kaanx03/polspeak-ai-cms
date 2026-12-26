package com.polspeak.content.lesson.domain;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.module.LessonModule;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The part of a lesson that its author writes. */
public record LessonContent(
    CefrLevel level,
    String title,
    String description,
    @Nullable UUID topicId,
    List<LessonModule> modules) {

  public LessonContent {
    modules = List.copyOf(modules);
  }
}
