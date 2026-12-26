package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Pictures, each with options to choose from. */
public record ImageChoiceModule(String id, @Nullable String title, List<Item> items)
    implements LessonModule {

  /** One picture and its choices. */
  public record Item(
      String id,
      @JsonProperty("image_url") @Nullable String imageUrl,
      @JsonProperty("image_name") @Nullable String imageName,
      List<String> options,
      @JsonProperty("correct_option") @Nullable String correctOption) {
    public Item {
      options = Lists.copy(options);
    }
  }

  public ImageChoiceModule {
    items = Lists.copy(items);
  }

  @Override
  public String type() {
    return "image_choice";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.text("title", title);
    findings.uniqueIds("items", items.stream().map(Item::id).toList());
    for (int i = 0; i < items.size(); i++) {
      Item item = items.get(i);
      String field = "items[" + i + "].";
      findings.media(field + "image_url", item.imageUrl());
      findings.text(field + "image_name", item.imageName());
      findings.choices(field + "options", item.options(), item.correctOption());
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.atLeast("items", items, 1);
    for (int i = 0; i < items.size(); i++) {
      Item item = items.get(i);
      String field = "items[" + i + "].";
      findings.required(field + "image_url", item.imageUrl());
      findings.completeChoices(field + "options", item.options(), item.correctOption());
    }
  }
}
