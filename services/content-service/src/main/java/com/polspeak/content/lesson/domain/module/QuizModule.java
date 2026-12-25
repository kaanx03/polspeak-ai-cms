package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/** A question with several options, exactly one of them correct. */
public record QuizModule(
    String id,
    @Nullable String question,
    List<Option> options,
    @JsonProperty("image_url") @Nullable String imageUrl,
    @JsonProperty("image_name") @Nullable String imageName,
    @JsonProperty("audio_url") @Nullable String audioUrl,
    @JsonProperty("audio_name") @Nullable String audioName)
    implements LessonModule {

  /** One possible answer. */
  public record Option(String id, @Nullable String text, @Nullable Boolean correct) {}

  public QuizModule {
    options = Lists.copy(options);
  }

  @Override
  public String type() {
    return "quiz";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.text("question", question);
    findings.media("image_url", imageUrl);
    findings.text("image_name", imageName);
    findings.media("audio_url", audioUrl);
    findings.text("audio_name", audioName);
    findings.uniqueIds("options", options.stream().map(Option::id).toList());
    findings.choices(
        "options",
        options.stream().map(o -> Objects.requireNonNullElse(o.text(), "")).toList(),
        null);
    if (correctOptions() > 1) {
      findings.add("options", "choose exactly one correct option");
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.required("question", question);
    if (options.size() < 2 || options.stream().anyMatch(o -> Findings.isBlank(o.text()))) {
      findings.add("options", "give at least two options and leave none empty");
    }
    if (correctOptions() != 1) {
      findings.add("options", "choose exactly one correct option");
    }
  }

  private long correctOptions() {
    return options.stream().filter(o -> Boolean.TRUE.equals(o.correct())).count();
  }
}
