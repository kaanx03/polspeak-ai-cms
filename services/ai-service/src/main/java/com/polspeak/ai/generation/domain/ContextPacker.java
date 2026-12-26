package com.polspeak.ai.generation.domain;

import java.util.Comparator;
import java.util.List;

/** Fits the most useful excerpts of existing lessons into a prompt of limited size. */
public final class ContextPacker {

  private static final int CHARACTERS_PER_TOKEN = 3;

  /** Sizes are rounded up to this many tokens, which keeps the table small. */
  private static final int TOKENS_PER_UNIT = 50;

  private final int maxExcerpts;
  private final int maxTokens;

  public ContextPacker(int maxExcerpts, int maxTokens) {
    this.maxExcerpts = maxExcerpts;
    this.maxTokens = maxTokens;
  }

  /** The chosen excerpts, the best first. */
  public List<Excerpt> pack(List<Excerpt> excerpts) {
    List<Excerpt> candidates = excerpts.stream().limit(maxExcerpts).toList();
    var items = candidates.stream().map(e -> new Knapsack.Item(units(e), e.score())).toList();
    return Knapsack.choose(items, maxTokens / TOKENS_PER_UNIT).stream()
        .map(candidates::get)
        .sorted(Comparator.comparingDouble(Excerpt::score).reversed())
        .toList();
  }

  private static int units(Excerpt excerpt) {
    int characters = excerpt.title().length() + excerpt.text().length();
    return Math.ceilDiv(characters, CHARACTERS_PER_TOKEN * TOKENS_PER_UNIT);
  }
}
