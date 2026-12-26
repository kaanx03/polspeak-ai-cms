package com.polspeak.content.search.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class WordsTest {

  @Test
  void splitsATextIntoWords() {
    assertThat(Words.of("Don’t stop: it's B2-level, 'isn't it'?"))
        .containsExactly("don't", "stop", "it's", "b2", "level", "isn't", "it");
  }

  @Test
  void keepsOnlyTheStemsOfWordsThatMatter() {
    assertThat(Words.terms("She was travelling to the teacher's cities"))
        .containsExactly("travel", "teacher", "citi");
  }

  /** Examples from the paper of M. F. Porter. */
  @ParameterizedTest
  @CsvSource({
    "caresses, caress",
    "ponies, poni",
    "cats, cat",
    "feed, feed",
    "agreed, agre",
    "plastered, plaster",
    "bled, bled",
    "motoring, motor",
    "sing, sing",
    "conflated, conflat",
    "troubled, troubl",
    "sized, size",
    "hopping, hop",
    "falling, fall",
    "hissing, hiss",
    "failing, fail",
    "filing, file",
    "happy, happi",
    "sky, sky",
    "relational, relat",
    "conditional, condit",
    "rational, ration",
    "digitizer, digit",
    "vietnamization, vietnam",
    "operator, oper",
    "hopefulness, hope",
    "formality, formal",
    "sensibility, sensibl",
    "triplicate, triplic",
    "electrical, electr",
    "goodness, good",
    "revival, reviv",
    "allowance, allow",
    "inference, infer",
    "airliner, airlin",
    "adjustable, adjust",
    "replacement, replac",
    "adoption, adopt",
    "effective, effect",
    "bowdlerize, bowdler",
    "probate, probat",
    "rate, rate",
    "cease, ceas",
    "controlling, control",
    "roll, roll"
  })
  void cutsEndings(String word, String stem) {
    assertThat(PorterStemmer.stem(word)).isEqualTo(stem);
  }
}
