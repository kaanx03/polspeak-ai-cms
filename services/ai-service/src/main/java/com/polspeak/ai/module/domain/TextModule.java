package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** A passage to read. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TextModule(
    String id,
    @Nullable String text,
    @JsonProperty("background_color") @Nullable String backgroundColor)
    implements LessonModule {

  @Override
  public ModuleType moduleType() {
    return ModuleType.TEXT;
  }

  @Override
  public Optional<String> structureProblem() {
    return Texts.blank(text) ? Optional.of("A text is empty.") : Optional.empty();
  }

  @Override
  public LessonModule repaired() {
    return new TextModule(id, Texts.tidy(text), backgroundColor);
  }

  @Override
  public List<String> visibleText() {
    return Texts.present(text);
  }

  @Override
  public List<String> filledText() {
    return Texts.present(text);
  }

  @Override
  public LessonModule withId(String newId) {
    return new TextModule(newId, text, backgroundColor);
  }
}
