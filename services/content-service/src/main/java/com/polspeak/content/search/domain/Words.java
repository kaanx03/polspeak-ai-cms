package com.polspeak.content.search.domain;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/** Splits a text into words, and words into the terms that are searched for. */
public final class Words {

  private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}](?:'?[\\p{L}\\p{N}])*");

  /** Words that say little about what a lesson is about. */
  private static final Set<String> STOP_WORDS =
      Set.of(
          "a", "an", "and", "are", "as", "at", "be", "but", "by", "for", "from", "had", "has",
          "have", "he", "her", "his", "i", "if", "in", "into", "is", "it", "its", "me", "my", "no",
          "not", "of", "on", "or", "our", "she", "so", "such", "that", "the", "their", "them",
          "then", "there", "these", "they", "this", "to", "was", "we", "were", "will", "with",
          "you", "your");

  private Words() {}

  /** All words in lower case, with a plain apostrophe. */
  public static List<String> of(String text) {
    return WORD.matcher(text.toLowerCase(Locale.ROOT).replace('’', '\''))
        .results()
        .map(MatchResult::group)
        .toList();
  }

  /** The stems of the words that matter for a search. */
  public static List<String> terms(String text) {
    return of(text).stream().filter(w -> !STOP_WORDS.contains(w)).map(PorterStemmer::stem).toList();
  }
}
