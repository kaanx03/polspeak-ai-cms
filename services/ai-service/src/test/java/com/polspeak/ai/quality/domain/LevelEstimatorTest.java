package com.polspeak.ai.quality.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.quality.TestLexicon;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LevelEstimatorTest {

  private static final Lexicon SMALL =
      new Lexicon(
          Map.of("run", 1, "big", 2, "die", 3, "cry", 4, "go", 1, "can", 1, "stop", 2),
          Map.of("went", List.of("go")));

  @Test
  void aShortStoryReadsAsB1() {
    check(
        "My sister has just returned from a trip to Spain. She had never travelled alone before,"
            + " so our parents were worried about her. Although she lost her passport on the second"
            + " day, the police were very helpful. She has already decided to visit another country"
            + " next summer.",
        1.2391,
        2.4639,
        0,
        2.592,
        CefrLevel.B1);
  }

  @Test
  void simpleSentencesReadAsA2() {
    check(
        "Anna lives in a small house. She has a dog and two cats. Every morning she drinks tea and"
            + " reads a book. Her brother works in a shop.",
        1.0,
        1.9459,
        0,
        1.509,
        CefrLevel.A2);
  }

  @Test
  void academicProseReadsAsC2() {
    check(
        "The unprecedented proliferation of digital surveillance has provoked considerable"
            + " controversy among scholars, who contend that existing legislation is woefully"
            + " inadequate. Proponents nevertheless maintain that such measures, however intrusive"
            + " they may appear, constitute an indispensable safeguard against increasingly"
            + " sophisticated threats to national security.",
        2.6053,
        3.0445,
        0.0952,
        6.111,
        CefrLevel.C2);
  }

  @Test
  void aTextWithoutWordsHasNoLevel() {
    assertThat(TestLexicon.ESTIMATOR.estimate("12 + 30 = 42.")).isEmpty();
  }

  @Test
  void regularEndingsLeadToTheBaseForm() {
    assertThat(List.of("running", "bigger", "biggest", "dies", "cries", "cried", "stopped"))
        .allSatisfy(word -> assertThat(SMALL.level(word)).isPresent());
    assertThat(SMALL.level("cried")).hasValue(4);
  }

  @Test
  void irregularFormsLeadToTheBaseForm() {
    assertThat(SMALL.level("went")).hasValue(1);
    assertThat(SMALL.level("xyz")).isEmpty();
  }

  @Test
  void aNegationCountsAsItsVerb() {
    var estimate = new LevelEstimator(SMALL).estimate("Can\u2019t go.").orElseThrow();

    assertThat(estimate.meanLevel()).isEqualTo(1);
    assertThat(estimate.unlistedShare()).isZero();
  }

  private static void check(
      String text, double mean, double length, double unlisted, double score, CefrLevel level) {
    LevelEstimate estimate = TestLexicon.ESTIMATOR.estimate(text).orElseThrow();
    assertThat(estimate.meanLevel()).isCloseTo(mean, within(0.0001));
    assertThat(estimate.sentenceLength()).isCloseTo(length, within(0.0001));
    assertThat(estimate.unlistedShare()).isCloseTo(unlisted, within(0.0001));
    assertThat(estimate.score()).isCloseTo(score, within(0.001));
    assertThat(estimate.level()).isEqualTo(level);
  }
}
