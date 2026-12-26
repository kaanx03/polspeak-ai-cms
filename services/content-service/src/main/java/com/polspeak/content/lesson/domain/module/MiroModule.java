package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** An embedded Miro page. */
public record MiroModule(String id, @Nullable String url) implements LessonModule {

  @Override
  public String type() {
    return "miro";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.embed("url", url, EmbedSite.MIRO);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
