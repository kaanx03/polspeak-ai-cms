package com.polspeak.ai.quality.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

/** Cuts a text into sentences and words. */
final class Words {

  private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])\\s+|\\n+");
  private static final Pattern WORD = Pattern.compile("[A-Za-z]+(?:'[A-Za-z]+)?");

  private Words() {}

  /** The words of each sentence; parts without a word are left out. */
  static List<List<String>> sentences(String text) {
    List<List<String>> sentences = new ArrayList<>();
    for (String part : SENTENCE_END.splitAsStream(text.replace('\u2019', '\'')).toList()) {
      List<String> words = WORD.matcher(part).results().map(MatchResult::group).toList();
      if (!words.isEmpty()) {
        sentences.add(words);
      }
    }
    return sentences;
  }

  static int count(String text) {
    return sentences(text).stream().mapToInt(List::size).sum();
  }
}
