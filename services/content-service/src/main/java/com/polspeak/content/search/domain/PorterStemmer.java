package com.polspeak.content.search.domain;

import java.util.List;

/**
 * Cuts endings off English words, so that "travelling" and "travels" are found by "travel". Follows
 * M. F. Porter, "An algorithm for suffix stripping" (1980), step by step.
 */
final class PorterStemmer {

  private record Rule(String ending, String replacement) {}

  private static final List<Rule> STEP_2 =
      List.of(
          new Rule("ational", "ate"),
          new Rule("tional", "tion"),
          new Rule("enci", "ence"),
          new Rule("anci", "ance"),
          new Rule("izer", "ize"),
          new Rule("abli", "able"),
          new Rule("alli", "al"),
          new Rule("entli", "ent"),
          new Rule("eli", "e"),
          new Rule("ousli", "ous"),
          new Rule("ization", "ize"),
          new Rule("ation", "ate"),
          new Rule("ator", "ate"),
          new Rule("alism", "al"),
          new Rule("iveness", "ive"),
          new Rule("fulness", "ful"),
          new Rule("ousness", "ous"),
          new Rule("aliti", "al"),
          new Rule("iviti", "ive"),
          new Rule("biliti", "ble"));

  private static final List<Rule> STEP_3 =
      List.of(
          new Rule("icate", "ic"),
          new Rule("ative", ""),
          new Rule("alize", "al"),
          new Rule("iciti", "ic"),
          new Rule("ical", "ic"),
          new Rule("ful", ""),
          new Rule("ness", ""));

  /** Longer endings come before the endings they contain. */
  private static final List<String> STEP_4 =
      List.of(
          "ement", "ance", "ence", "able", "ible", "ment", "ant", "ent", "ism", "ate", "iti", "ous",
          "ive", "ize", "ion", "al", "er", "ic", "ou");

  private PorterStemmer() {}

  static String stem(String word) {
    if (word.length() < 3 || !word.chars().allMatch(c -> c >= 'a' && c <= 'z')) {
      return word.endsWith("'s") ? stem(word.substring(0, word.length() - 2)) : word;
    }
    String stem = plural(word);
    stem = pastAndIng(stem);
    if (stem.endsWith("y") && hasVowel(cut(stem, 1))) {
      stem = cut(stem, 1) + "i";
    }
    stem = replace(stem, STEP_2);
    stem = replace(stem, STEP_3);
    stem = withoutSuffix(stem);
    return withoutLastE(stem);
  }

  /** Step 1a. */
  private static String plural(String word) {
    if (word.endsWith("sses") || word.endsWith("ies")) {
      return cut(word, 2);
    }
    return word.endsWith("s") && !word.endsWith("ss") ? cut(word, 1) : word;
  }

  /** Step 1b. */
  private static String pastAndIng(String word) {
    if (word.endsWith("eed")) {
      return measure(cut(word, 3)) > 0 ? cut(word, 1) : word;
    }
    String stem;
    if (word.endsWith("ed")) {
      stem = cut(word, 2);
    } else if (word.endsWith("ing")) {
      stem = cut(word, 3);
    } else {
      return word;
    }
    if (!hasVowel(stem)) {
      return word;
    }
    if (stem.endsWith("at") || stem.endsWith("bl") || stem.endsWith("iz")) {
      return stem + "e";
    }
    if (endsWithDouble(stem) && "lsz".indexOf(stem.charAt(stem.length() - 1)) < 0) {
      return cut(stem, 1);
    }
    return measure(stem) == 1 && endsShort(stem) ? stem + "e" : stem;
  }

  /** Steps 2 and 3: the first ending that fits decides, whether it is replaced or not. */
  private static String replace(String word, List<Rule> rules) {
    for (Rule rule : rules) {
      if (word.endsWith(rule.ending())) {
        String stem = cut(word, rule.ending().length());
        return measure(stem) > 0 ? stem + rule.replacement() : word;
      }
    }
    return word;
  }

  /** Step 4. */
  private static String withoutSuffix(String word) {
    for (String ending : STEP_4) {
      if (word.endsWith(ending)) {
        String stem = cut(word, ending.length());
        boolean allowed = !ending.equals("ion") || stem.endsWith("s") || stem.endsWith("t");
        return allowed && measure(stem) > 1 ? stem : word;
      }
    }
    return word;
  }

  /** Step 5. */
  private static String withoutLastE(String word) {
    String result = word;
    if (word.endsWith("e")) {
      String stem = cut(word, 1);
      int measure = measure(stem);
      if (measure > 1 || (measure == 1 && !endsShort(stem))) {
        result = stem;
      }
    }
    return result.endsWith("ll") && measure(result) > 1 ? cut(result, 1) : result;
  }

  private static String cut(String word, int letters) {
    return word.substring(0, word.length() - letters);
  }

  private static boolean isConsonant(String word, int i) {
    return switch (word.charAt(i)) {
      case 'a', 'e', 'i', 'o', 'u' -> false;
      case 'y' -> i == 0 || !isConsonant(word, i - 1);
      default -> true;
    };
  }

  /** How often a consonant follows a vowel. */
  private static int measure(String stem) {
    int count = 0;
    for (int i = 1; i < stem.length(); i++) {
      if (isConsonant(stem, i) && !isConsonant(stem, i - 1)) {
        count++;
      }
    }
    return count;
  }

  private static boolean hasVowel(String stem) {
    for (int i = 0; i < stem.length(); i++) {
      if (!isConsonant(stem, i)) {
        return true;
      }
    }
    return false;
  }

  private static boolean endsWithDouble(String stem) {
    int last = stem.length() - 1;
    return last > 0 && stem.charAt(last) == stem.charAt(last - 1) && isConsonant(stem, last);
  }

  /** Consonant, vowel, consonant, where the last one is not w, x or y. */
  private static boolean endsShort(String stem) {
    int last = stem.length() - 1;
    return last >= 2
        && isConsonant(stem, last)
        && !isConsonant(stem, last - 1)
        && isConsonant(stem, last - 2)
        && "wxy".indexOf(stem.charAt(last)) < 0;
  }
}
