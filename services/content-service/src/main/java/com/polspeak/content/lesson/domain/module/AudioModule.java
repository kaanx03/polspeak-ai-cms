package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** One or more recordings. */
public record AudioModule(
    String id, @JsonProperty("play_mode") @Nullable AudioPlayMode playMode, List<Item> items)
    implements LessonModule {

  /** One recording. */
  public record Item(
      String id,
      @JsonProperty("audio_url") @Nullable String audioUrl,
      @JsonProperty("audio_name") @Nullable String audioName,
      @Nullable String title) {}

  public AudioModule {
    items = Lists.copy(items);
  }

  @Override
  public String type() {
    return "audio";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.uniqueIds("items", items.stream().map(Item::id).toList());
    for (int i = 0; i < items.size(); i++) {
      String field = "items[" + i + "].";
      findings.media(field + "audio_url", items.get(i).audioUrl());
      findings.text(field + "audio_name", items.get(i).audioName());
      findings.text(field + "title", items.get(i).title());
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.atLeast("items", items, 1);
    for (int i = 0; i < items.size(); i++) {
      findings.required("items[" + i + "].audio_url", items.get(i).audioUrl());
    }
  }
}
