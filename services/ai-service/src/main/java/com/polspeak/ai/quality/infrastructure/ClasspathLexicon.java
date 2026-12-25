package com.polspeak.ai.quality.infrastructure;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.quality.domain.Lexicon;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/** Reads the word lists that the build packs into the service. */
public final class ClasspathLexicon {

  private static final Pattern SPELLINGS = Pattern.compile("/");
  private static final Pattern SPACE = Pattern.compile("\\s+");

  private ClasspathLexicon() {}

  public static Lexicon load() {
    return parse(read("/lexicon/words.csv"), read("/lexicon/irregular.txt"));
  }

  /**
   * Builds a lexicon.
   *
   * @param words lines {@code headword,CEFR} after a header line
   * @param irregular lines {@code form base ...}
   */
  static Lexicon parse(List<String> words, List<String> irregular) {
    Map<String, Integer> levels = new HashMap<>();
    for (String line : words.subList(1, words.size())) {
      int comma = line.lastIndexOf(',');
      int level = CefrLevel.valueOf(line.substring(comma + 1).strip()).rank();
      for (String spelling : SPELLINGS.splitAsStream(line.substring(0, comma)).toList()) {
        String word = spelling.strip().toLowerCase(Locale.ROOT);
        if (!word.isEmpty() && !SPACE.matcher(word).find()) {
          levels.merge(word, level, Math::min);
        }
      }
    }
    Map<String, List<String>> bases = new HashMap<>();
    for (String line : irregular) {
      List<String> forms = SPACE.splitAsStream(line.strip()).toList();
      for (String base : forms.subList(1, forms.size())) {
        bases.computeIfAbsent(forms.getFirst(), _ -> new ArrayList<>()).add(base);
      }
    }
    return new Lexicon(levels, bases);
  }

  private static List<String> read(String resource) {
    try (InputStream in = ClasspathLexicon.class.getResourceAsStream(resource)) {
      if (in == null) {
        throw new IllegalStateException("The word list " + resource + " is missing");
      }
      return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
