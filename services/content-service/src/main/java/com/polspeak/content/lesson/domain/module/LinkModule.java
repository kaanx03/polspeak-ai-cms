package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** A web page of any site. */
public record LinkModule(String id, @Nullable String url, @Nullable Integer height)
    implements LessonModule {

  @Override
  public String type() {
    return "link";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.link("url", url);
    if (height != null && (height < 100 || height > 2000)) {
      findings.add("height", "the height must be between 100 and 2000");
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
