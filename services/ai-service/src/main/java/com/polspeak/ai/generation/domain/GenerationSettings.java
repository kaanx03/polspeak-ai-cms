package com.polspeak.ai.generation.domain;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What a teacher asked for. */
public record GenerationSettings(
    CefrLevel level,
    UUID topicId,
    LessonLength length,
    List<ModuleType> moduleTypes,
    @Nullable String note) {

  public GenerationSettings {
    moduleTypes = List.copyOf(moduleTypes);
  }
}
