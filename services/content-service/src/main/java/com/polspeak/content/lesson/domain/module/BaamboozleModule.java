package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** An embedded Baamboozle page. */
public record BaamboozleModule(String id, @Nullable String url) implements LessonModule {

  @Override
  public String type() {
    return "baamboozle";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.embed("url", url, EmbedSite.BAAMBOOZLE);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
