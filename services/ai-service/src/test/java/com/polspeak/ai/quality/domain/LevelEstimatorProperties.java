package com.polspeak.ai.quality.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Map;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

class LevelEstimatorProperties {

  private static final List<String> LISTED =
      List.of("cat", "house", "answer", "achieve", "adverse");

  private final LevelEstimator estimator =
      new LevelEstimator(
          new Lexicon(
              Map.of("cat", 1, "house", 2, "answer", 3, "achieve", 4, "adverse", 5), Map.of()));

  @Property
  void repeatingATextKeepsItsScore(@ForAll("sentences") List<String> sentences) {
    String text = String.join("\n", sentences);

    assertThat(score(text + "\n" + text)).isCloseTo(score(text), within(1e-9));
  }

  @Property
  void aHarderListedWordNeverLowersTheScore(@ForAll("sentences") List<String> sentences) {
    String text = String.join("\n", sentences);

    assertThat(score(text.replaceFirst("cat|house|answer|achieve", "adverse")))
        .isGreaterThanOrEqualTo(score(text) - 1e-9);
  }

  @Property
  void namesDoNotChangeTheMeanLevel(@ForAll("sentences") List<String> sentences) {
    String text = String.join("\n", sentences);

    assertThat(mean("Zorblat " + text)).isEqualTo(mean(text));
  }

  @Provide
  Arbitrary<List<String>> sentences() {
    return Arbitraries.of(LISTED)
        .list()
        .ofMinSize(1)
        .ofMaxSize(12)
        .map(words -> String.join(" ", words) + ".")
        .list()
        .ofMinSize(1)
        .ofMaxSize(6);
  }

  private double score(String text) {
    return estimator.estimate(text).orElseThrow().score();
  }

  private double mean(String text) {
    return estimator.estimate(text).orElseThrow().meanLevel();
  }
}
