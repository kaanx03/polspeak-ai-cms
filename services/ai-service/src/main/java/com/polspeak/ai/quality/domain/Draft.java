package com.polspeak.ai.quality.domain;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.ModuleType;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Modules to check, with what was asked for.
 *
 * @param ownerId the teacher whose lessons a whole lesson must not repeat, or null for a single
 *     exercise
 */
public record Draft(
    List<LessonModule> modules,
    CefrLevel level,
    List<ModuleType> requestedTypes,
    @Nullable UUID ownerId) {

  /** A single exercise, which is not compared with whole lessons. */
  public Draft(List<LessonModule> modules, CefrLevel level, List<ModuleType> requestedTypes) {
    this(modules, level, requestedTypes, null);
  }
}
