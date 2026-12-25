package com.polspeak.content.lesson.domain.module;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Pairs that the student puts together. */
public record MatchingModule(
    String id, @JsonProperty("matching_type") @Nullable MatchingType matchingType, List<Pair> pairs)
    implements LessonModule {

  /** A word and its definition or picture. */
  public record Pair(
      String id,
      @Nullable String left,
      @Nullable String right,
      @JsonProperty("right_image_url") @Nullable String rightImageUrl) {}

  public MatchingModule {
    pairs = Lists.copy(pairs);
  }

  @Override
  public String type() {
    return "matching";
  }

  @Override
  public void checkDraft(Findings findings) {
    findings.uniqueIds("pairs", pairs.stream().map(Pair::id).toList());
    for (int i = 0; i < pairs.size(); i++) {
      String field = "pairs[" + i + "].";
      findings.text(field + "left", pairs.get(i).left());
      findings.text(field + "right", pairs.get(i).right());
      findings.media(field + "right_image_url", pairs.get(i).rightImageUrl());
    }
  }

  @Override
  public void checkComplete(Findings findings) {
    findings.atLeast("pairs", pairs, 2);
    for (int i = 0; i < pairs.size(); i++) {
      String field = "pairs[" + i + "].";
      findings.required(field + "left", pairs.get(i).left());
      if (matchingType == MatchingType.WORD_IMAGE) {
        findings.required(field + "right_image_url", pairs.get(i).rightImageUrl());
      } else {
        findings.required(field + "right", pairs.get(i).right());
      }
    }
  }
}
