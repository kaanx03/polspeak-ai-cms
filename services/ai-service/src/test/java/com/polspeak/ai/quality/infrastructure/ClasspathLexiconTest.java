package com.polspeak.ai.quality.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ClasspathLexiconTest {

  @Test
  void readsSpellingsKeepsTheEasiestLevelAndLeavesOutPhrases() {
    var lexicon =
        ClasspathLexicon.parse(
            List.of("headword,CEFR", "Colour/color,A2", "color,A1", "ice cream,A1"),
            List.of("geese goose"));

    assertThat(lexicon.levels()).containsOnlyKeys("colour", "color");
    assertThat(lexicon.level("color")).hasValue(1);
    assertThat(lexicon.irregular()).containsEntry("geese", List.of("goose"));
  }
}
