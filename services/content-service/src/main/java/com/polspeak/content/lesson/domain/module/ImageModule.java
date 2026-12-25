package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** One or more pictures. */
public record ImageModule(String id, List<Item> items) implements LessonModule {

  /** One picture with its caption. */
  public record Item(
      String id,
      @JsonProperty("image_url") @Nullable String imageUrl,
      @JsonProperty("image_name") @Nullable String imageName,
      @Nullable String caption,
      @Nullable ImageOrientation orientation) {}

  public ImageModule {
    items = Lists.copy(items);
  }

  @Override
  public String type() {
    return "image";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.uniqueIds("items", items.stream().map(Item::id).toList());
    for (int i = 0; i < items.size(); i++) {
      String field = "items[" + i + "].";
      findings.media(field + "image_url", items.get(i).imageUrl());
      findings.text(field + "image_name", items.get(i).imageName());
      findings.text(field + "caption", items.get(i).caption());
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.atLeast("items", items, 1);
    for (int i = 0; i < items.size(); i++) {
      findings.required("items[" + i + "].image_url", items.get(i).imageUrl());
    }
  }
}
