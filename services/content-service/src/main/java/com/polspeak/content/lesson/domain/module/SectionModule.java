package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** A heading that divides a lesson. */
public record SectionModule(String id, @Nullable String title) implements LessonModule {

  @Override
  public String type() {
    return "section";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.text("title", title);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("title", title);
  }
}
