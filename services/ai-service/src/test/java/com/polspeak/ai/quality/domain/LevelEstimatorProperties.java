package com.polspeak.ai.quality.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

class LevelEstimatorProperties {

  private static final List<String> LISTED =
      List.of("cat", "house", "answer", "achieve", "adverse");

  private final LevelEstimator estimator =
      new LevelEstimator(
          new Lexicon(
              Map.of("cat", 1, "house", 2, "answer", 3, "achieve", 4, "adverse", 5), Map.of()));

  @RepeatedTest(1000)
  void repeatingATextKeepsItsScore(RepetitionInfo info) {
    String text = text(info);

    assertThat(score(text + "\n" + text)).isCloseTo(score(text), within(1e-9));
  }

  @RepeatedTest(1000)
  void aHarderListedWordNeverLowersTheScore(RepetitionInfo info) {
    String text = text(info);

    assertThat(score(text.replaceFirst("cat|house|answer|achieve", "adverse")))
        .isGreaterThanOrEqualTo(score(text) - 1e-9);
  }

  @RepeatedTest(1000)
  void namesDoNotChangeTheMeanLevel(RepetitionInfo info) {
    String text = text(info);

    assertThat(mean("Zorblat " + text)).isEqualTo(mean(text));
  }

  /** One to six sentences of one to twelve words. */
  private static String text(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    return Stream.generate(() ->
            random
                .ints(random.nextInt(1, 13), 0, LISTED.size())
                .mapToObj(LISTED::get)
                .collect(Collectors.joining(" ", "", ".")))
        .limit(random.nextInt(1, 7))
        .collect(Collectors.joining("\n"));
  }

  private double score(String text) {
    return estimator.estimate(text).orElseThrow().score();
  }

  private double mean(String text) {
    return estimator.estimate(text).orElseThrow().meanLevel();
  }
}
