package com.polspeak.ai.quality.domain;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.ModuleType;
import java.util.List;

/** Modules to check, with what was asked for. */
public record Draft(List<LessonModule> modules, CefrLevel level, List<ModuleType> requestedTypes) {}
