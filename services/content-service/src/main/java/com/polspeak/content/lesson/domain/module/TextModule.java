package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.jspecify.annotations.Nullable;

/** A passage of text in simple markup. */
public record TextModule(
    String id,
    @Nullable String text,
    @JsonProperty("background_color") @Nullable String backgroundColor)
    implements LessonModule {

  @Override
  public String type() {
    return "text";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.text("text", text);
    if (backgroundColor != null && !backgroundColor.matches("#[0-9a-fA-F]{6}")) {
      findings.add("background_color", "the background color must look like #aabbcc");
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("text", text);
  }
}
