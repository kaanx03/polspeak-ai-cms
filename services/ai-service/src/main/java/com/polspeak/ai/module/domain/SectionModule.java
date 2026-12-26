package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** A heading. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SectionModule(String id, @Nullable String title) implements LessonModule {

  @Override
  public ModuleType moduleType() {
    return ModuleType.SECTION;
  }

  @Override
  public Optional<String> structureProblem() {
    return Texts.blank(title) ? Optional.of("A section has no title.") : Optional.empty();
  }

  @Override
  public LessonModule repaired() {
    return new SectionModule(id, Texts.tidy(title));
  }

  @Override
  public List<String> visibleText() {
    return Texts.present(title);
  }

  @Override
  public List<String> filledText() {
    return List.of();
  }

  @Override
  public LessonModule withId(String newId) {
    return new SectionModule(newId, title);
  }
}
