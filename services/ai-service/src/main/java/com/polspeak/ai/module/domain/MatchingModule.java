package com.polspeak.ai.module.domain;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;

/** Pairs to put together. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MatchingModule(
    String id, @JsonProperty("matching_type") @Nullable String matchingType, List<Pair> pairs)
    implements LessonModule {

  private static final String WORD_IMAGE = "WORD_IMAGE";

  /** A word and what belongs to it. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Pair(
      String id,
      @Nullable String left,
      @Nullable String right,
      @JsonProperty("right_image_url") @Nullable String rightImageUrl) {}

  public MatchingModule {
    pairs = Texts.items(pairs);
  }

  @Override
  public ModuleType moduleType() {
    return ModuleType.MATCHING;
  }

  @Override
  public Optional<String> structureProblem() {
    boolean images = WORD_IMAGE.equals(matchingType);
    if (pairs.size() < 2
        || pairs.stream()
            .anyMatch(p -> Texts.blank(p.left()) || (!images && Texts.blank(p.right())))) {
      return Optional.of("A matching exercise needs at least two complete pairs.");
    }
    boolean repeated =
        Texts.repeats(pairs, Pair::left) || (!images && Texts.repeats(pairs, Pair::right));
    return repeated ? Optional.of("A matching exercise repeats an entry.") : Optional.empty();
  }

  @Override
  public LessonModule repaired() {
    return new MatchingModule(
        id,
        matchingType,
        pairs.stream()
            .map(p ->
                new Pair(p.id(), Texts.tidy(p.left()), Texts.tidy(p.right()), p.rightImageUrl()))
            .toList());
  }

  @Override
  public List<String> visibleText() {
    return pairs.stream()
        .flatMap(p -> Texts.present(p.left(), p.right(), p.rightImageUrl()).stream())
        .toList();
  }

  @Override
  public List<String> filledText() {
    return pairs.stream().map(p -> String.join(" ", Texts.present(p.left(), p.right()))).toList();
  }

  @Override
  public LessonModule withId(String newId) {
    return new MatchingModule(
        newId,
        matchingType,
        IntStream.range(0, pairs.size())
            .mapToObj(i -> {
              Pair p = pairs.get(i);
              return new Pair(String.valueOf(i + 1), p.left(), p.right(), p.rightImageUrl());
            })
            .toList());
  }

  @Override
  public LessonModule withoutFiles() {
    return new MatchingModule(
        id,
        matchingType,
        pairs.stream().map(p -> new Pair(p.id(), p.left(), p.right(), null)).toList());
  }

  @Override
  public LessonModule keepingFilesOf(LessonModule earlier) {
    if (!(earlier instanceof MatchingModule old)) {
      return this;
    }
    return new MatchingModule(
        id,
        old.matchingType,
        pairs.stream()
            .map(p ->
                old.pairs.stream()
                    .filter(o -> Texts.key(o.left()).equals(Texts.key(p.left())))
                    .findFirst()
                    .map(o -> new Pair(p.id(), p.left(), p.right(), o.rightImageUrl()))
                    .orElse(p))
            .toList());
  }
}
