package com.polspeak.content.lesson.domain.module;

import org.jspecify.annotations.Nullable;

/** A YouTube video. */
public record YoutubeModule(String id, @Nullable String url, @Nullable String title)
    implements LessonModule {

  @Override
  public String type() {
    return "youtube";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.embed("url", url, EmbedSite.YOUTUBE);
    findings.text("title", title);
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("url", url);
  }
}
