package com.polspeak.ai.module.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/** Small text rules shared by the modules. */
final class Texts {

  private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\d{1,3})}}");
  private static final Pattern SPACES = Pattern.compile("[ \\t\\x0B\\f\\r\\u00A0]+");
  private static final Pattern EMPTY_LINES = Pattern.compile(" ?\\n ?(?:\\n ?)+");

  private Texts() {}

  static <T> List<T> items(@Nullable List<T> list) {
    return list == null ? List.of() : list.stream().filter(Objects::nonNull).toList();
  }

  static boolean blank(@Nullable String text) {
    return text == null || text.isBlank();
  }

  static List<String> present(@Nullable String... texts) {
    return Stream.of(texts).filter(Objects::nonNull).filter(t -> !t.isBlank()).toList();
  }

  /** Removes extra spaces and empty lines. */
  static @Nullable String tidy(@Nullable String text) {
    if (text == null) {
      return null;
    }
    String spaced = SPACES.matcher(text).replaceAll(" ");
    return EMPTY_LINES.matcher(spaced).replaceAll("\n\n").strip();
  }

  static String key(@Nullable String text) {
    String tidy = tidy(text);
    return tidy == null ? "" : tidy.toLowerCase(Locale.ROOT);
  }

  static <T> boolean repeats(List<T> items, Function<T, @Nullable String> name) {
    return items.stream().map(name).map(Texts::key).distinct().count() < items.size();
  }

  /** Keeps the first of the items with the same name, merged with the later ones. */
  static <T> List<T> distinct(
      List<T> items, Function<T, @Nullable String> name, BinaryOperator<T> merge) {
    Map<String, T> byName = new LinkedHashMap<>();
    items.forEach(item -> byName.merge(key(name.apply(item)), item, merge));
    return new ArrayList<>(byName.values());
  }

  /** Whether the text holds the placeholders 1 to {@code blanks}, each once. */
  static boolean hasPlaceholders(@Nullable String text, int blanks) {
    if (text == null) {
      return false;
    }
    List<Integer> found =
        PLACEHOLDER
            .matcher(text)
            .results()
            .map(r -> Integer.parseInt(r.group(1)))
            .sorted()
            .toList();
    if (found.size() != blanks) {
      return false;
    }
    for (int i = 0; i < blanks; i++) {
      if (found.get(i) != i + 1) {
        return false;
      }
    }
    return true;
  }

  /** Puts the answers in the places of the placeholders. */
  static String fill(@Nullable String text, List<@Nullable String> answers) {
    if (text == null) {
      return "";
    }
    return PLACEHOLDER
        .matcher(text)
        .replaceAll(match -> {
          int index = Integer.parseInt(match.group(1)) - 1;
          String answer = index >= 0 && index < answers.size() ? answers.get(index) : null;
          return Matcher.quoteReplacement(answer == null ? "" : answer);
        });
  }
}
