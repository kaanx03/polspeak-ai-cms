package com.polspeak.ai.quality.domain;

import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.ModuleType;
import java.util.List;
import java.util.Optional;

/** The shape of each module, and that the lesson holds what was asked for. */
public final class StructureCheck implements QualityCheck {

  @Override
  public CheckKind kind() {
    return CheckKind.STRUCTURE;
  }

  @Override
  public Optional<String> problem(Draft draft) {
    List<LessonModule> modules = draft.modules();
    if (modules.isEmpty()) {
      return Optional.of("The lesson is empty.");
    }
    Optional<String> broken =
        modules.stream().flatMap(m -> m.structureProblem().stream()).findFirst();
    if (broken.isPresent()) {
      return broken;
    }
    if (modules.stream().map(LessonModule::id).distinct().count() < modules.size()) {
      return Optional.of("Two modules have the same id.");
    }
    List<ModuleType> present = modules.stream().map(LessonModule::moduleType).toList();
    if (!present.containsAll(draft.requestedTypes())) {
      return Optional.of("A requested kind of module is missing.");
    }
    return draft.requestedTypes().containsAll(present)
        ? Optional.empty()
        : Optional.of("The lesson holds a kind of module that was not requested.");
  }
}
