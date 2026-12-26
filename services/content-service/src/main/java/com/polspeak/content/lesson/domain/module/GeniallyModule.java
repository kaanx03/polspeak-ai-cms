package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** An embedded Genially page. */
public record GeniallyModule(String id, @Nullable String url) implements LessonModule {

  @Override
  public String type() {
    return "genially";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.embed("url", url, EmbedSite.GENIALLY);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
