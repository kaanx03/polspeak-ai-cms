package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** A list of words to learn. */
public record VocabularyModule(String id, @Nullable String title, List<Item> items)
    implements LessonModule {

  /** One word, explained by a definition or a picture. */
  public record Item(
      String id,
      @Nullable String word,
      @Nullable String definition,
      @JsonProperty("image_url") @Nullable String imageUrl,
      @JsonProperty("image_name") @Nullable String imageName,
      @JsonProperty("audio_url") @Nullable String audioUrl,
      @JsonProperty("audio_name") @Nullable String audioName) {}

  public VocabularyModule {
    items = Lists.copy(items);
  }

  @Override
  public String type() {
    return "vocabulary";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.text("title", title);
    findings.uniqueIds("items", items.stream().map(Item::id).toList());
    for (int i = 0; i < items.size(); i++) {
      Item item = items.get(i);
      String field = "items[" + i + "].";
      findings.text(field + "word", item.word());
      findings.text(field + "definition", item.definition());
      findings.media(field + "image_url", item.imageUrl());
      findings.text(field + "image_name", item.imageName());
      findings.media(field + "audio_url", item.audioUrl());
      findings.text(field + "audio_name", item.audioName());
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.atLeast("items", items, 1);
    for (int i = 0; i < items.size(); i++) {
      Item item = items.get(i);
      findings.required("items[" + i + "].word", item.word());
      if (Findings.isBlank(item.definition()) && Findings.isBlank(item.imageUrl())) {
        findings.add("items[" + i + "].definition", "give a definition or a picture");
      }
    }
  }
}
