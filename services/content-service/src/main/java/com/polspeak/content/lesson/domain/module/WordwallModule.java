package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** An embedded Wordwall page. */
public record WordwallModule(String id, @Nullable String url) implements LessonModule {

  @Override
  public String type() {
    return "wordwall";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.embed("url", url, EmbedSite.WORDWALL);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
