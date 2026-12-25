package com.polspeak.ai.quality.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * The level at which each English word is learnt, with the base forms of irregular words.
 *
 * @param levels base form in lower case to a level from 1 (A1) to 6 (C2)
 * @param irregular irregular form to its base forms
 */
public record Lexicon(Map<String, Integer> levels, Map<String, List<String>> irregular) {

  private record Ending(String suffix, String replacement) {}

  private static final List<Ending> ENDINGS =
      List.of(
          new Ending("ies", "y"),
          new Ending("es", "e"),
          new Ending("es", ""),
          new Ending("s", ""),
          new Ending("ied", "y"),
          new Ending("ed", "e"),
          new Ending("ed", ""),
          new Ending("ing", "e"),
          new Ending("ing", ""),
          new Ending("er", "e"),
          new Ending("er", ""),
          new Ending("est", "e"),
          new Ending("est", ""));

  public Lexicon {
    levels = Map.copyOf(levels);
    irregular = Map.copyOf(irregular);
  }

  /** The level of a word in lower case: as listed, else of its irregular or regular base form. */
  public OptionalInt level(String word) {
    Integer listed = levels.get(word);
    if (listed != null) {
      return OptionalInt.of(listed);
    }
    OptionalInt irregularBase = easiest(irregular.getOrDefault(word, List.of()));
    return irregularBase.isPresent() ? irregularBase : easiest(regularBases(word));
  }

  private OptionalInt easiest(List<String> bases) {
    return bases.stream()
        .map(levels::get)
        .filter(Objects::nonNull)
        .mapToInt(Integer::intValue)
        .min();
  }

  private static List<String> regularBases(String word) {
    List<String> bases = new ArrayList<>();
    for (Ending ending : ENDINGS) {
      int stem = word.length() - ending.suffix().length();
      if (stem >= 2 && word.endsWith(ending.suffix())) {
        String base = word.substring(0, stem) + ending.replacement();
        bases.add(base);
        int length = base.length();
        if (length > 3 && base.charAt(length - 1) == base.charAt(length - 2)) {
          bases.add(base.substring(0, length - 1));
        }
      }
    }
    return bases;
  }
}
