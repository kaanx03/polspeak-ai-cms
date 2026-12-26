package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** An embedded Quizlet page. */
public record QuizletModule(String id, @Nullable String url) implements LessonModule {

  @Override
  public String type() {
    return "quizlet";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.embed("url", url, EmbedSite.QUIZLET);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
