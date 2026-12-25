package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** A document to read. */
public record PdfModule(String id, @Nullable String url, @Nullable String name)
    implements LessonModule {

  @Override
  public String type() {
    return "pdf";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.media("url", url);
    findings.text("name", name);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
