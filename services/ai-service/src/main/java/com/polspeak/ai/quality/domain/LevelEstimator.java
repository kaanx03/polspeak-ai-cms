package com.polspeak.ai.quality.domain;

import com.polspeak.ai.module.domain.CefrLevel;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

/** Estimates the CEFR level of an English text from its words and the length of its sentences. */
public final class LevelEstimator {

  private static final double BASE = -2.69;
  private static final double PER_LEVEL = 1.28;
  private static final double PER_SENTENCE_LENGTH = 1.50;
  private static final double PER_UNLISTED_SHARE = 9.44;

  private static final Map<String, String> NEGATIONS =
      Map.of("can't", "can", "won't", "will", "shan't", "shall");
  private static final List<String> CONTRACTIONS =
      List.of("n't", "'s", "'re", "'ve", "'ll", "'d", "'m");

  private final Lexicon lexicon;

  public LevelEstimator(Lexicon lexicon) {
    this.lexicon = lexicon;
  }

  /** Empty if the text has no word to judge. */
  public Optional<LevelEstimate> estimate(String text) {
    List<List<String>> sentences = Words.sentences(text);
    int words = 0;
    int listed = 0;
    int unlisted = 0;
    long levels = 0;
    for (List<String> sentence : sentences) {
      for (String word : sentence) {
        words++;
        OptionalInt level = lexicon.level(base(word.toLowerCase(Locale.ROOT)));
        if (level.isPresent()) {
          listed++;
          levels += level.getAsInt();
        } else if (!Character.isUpperCase(word.charAt(0))) {
          unlisted++; // an unlisted word with a capital letter counts as a name
        }
      }
    }
    if (listed + unlisted == 0) {
      return Optional.empty();
    }
    double mean = listed == 0 ? 0 : (double) levels / listed;
    double length = Math.log((double) words / sentences.size());
    double share = (double) unlisted / (listed + unlisted);
    double score =
        BASE + PER_LEVEL * mean + PER_SENTENCE_LENGTH * length + PER_UNLISTED_SHARE * share;
    CefrLevel level = CefrLevel.ofRank((int) Math.floor(score + 0.5));
    return Optional.of(new LevelEstimate(score, mean, length, share, level));
  }

  private static String base(String word) {
    String negation = NEGATIONS.get(word);
    if (negation != null) {
      return negation;
    }
    return CONTRACTIONS.stream()
        .filter(word::endsWith)
        .findFirst()
        .map(c -> word.substring(0, word.length() - c.length()))
        .orElse(word);
  }
}
