package com.polspeak.ai.quality.domain;

import com.polspeak.ai.module.domain.LessonModule;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Rejects HTML, links and text that is not English. Text counts as English if at least 90% of its
 * letters are A to Z and, from 30 words on, at least one word in ten is a very common English word.
 */
public final class SafetyCheck implements QualityCheck {

  private static final Pattern HTML = Pattern.compile("<\\s*[A-Za-z!/][^>]*>|&[A-Za-z]{2,8};");
  private static final Pattern LINK =
      Pattern.compile(
          "(?i)\\b(?:https?|ftp|mailto|javascript|data):\\S|\\bwww\\.\\S|]\\(\\s*\\S+\\)");
  private static final double LATIN_SHARE = 0.9;
  private static final double COMMON_SHARE = 0.1;
  private static final int ENOUGH_WORDS = 30;

  /** Without words that are also common in Polish, such as "a", "do", "i", "on" and "to". */
  private static final Set<String> COMMON =
      Set.of(
          "an", "and", "are", "at", "be", "because", "but", "by", "can", "for", "from", "had",
          "has", "have", "he", "her", "his", "in", "is", "it", "like", "not", "of", "or", "our",
          "she", "that", "the", "their", "there", "they", "this", "very", "was", "were", "what",
          "when", "who", "will", "with", "you", "your");

  @Override
  public CheckKind kind() {
    return CheckKind.SAFETY;
  }

  @Override
  public Optional<String> problem(Draft draft) {
    List<String> texts =
        draft.modules().stream().map(LessonModule::visibleText).flatMap(List::stream).toList();
    if (texts.stream().anyMatch(t -> HTML.matcher(t).find())) {
      return Optional.of("The text contains HTML.");
    }
    if (texts.stream().anyMatch(t -> LINK.matcher(t).find())) {
      return Optional.of("The text contains a link.");
    }
    return isEnglish(String.join("\n", texts))
        ? Optional.empty()
        : Optional.of("The text does not look like English.");
  }

  private static boolean isEnglish(String text) {
    long letters = text.codePoints().filter(Character::isLetter).count();
    long latin =
        text.codePoints().filter(c -> (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')).count();
    if (latin < LATIN_SHARE * letters) {
      return false;
    }
    List<String> words = Words.sentences(text).stream().flatMap(List::stream).toList();
    long common = words.stream().filter(w -> COMMON.contains(w.toLowerCase(Locale.ROOT))).count();
    return words.size() < ENOUGH_WORDS || common >= COMMON_SHARE * words.size();
  }
}
