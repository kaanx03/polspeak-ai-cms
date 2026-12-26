package com.polspeak.content.lesson.domain.module;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class LessonTextTest {

  private static final List<LessonModule> MODULES =
      List.of(
          new SectionModule("1", "Warm-up"),
          new TextModule("2", "Read this.", null),
          new FillInBlankModule(
              "3",
              "She {{1}} to the {{2}}.",
              List.of(
                  new FillInBlankModule.Blank("1", "went", List.of("walked")),
                  new FillInBlankModule.Blank("2", null, List.of()))),
          new QuizModule(
              "4",
              "Which one?",
              List.of(
                  new QuizModule.Option("1", "Right", true),
                  new QuizModule.Option("2", "Wrong", false)),
              null,
              "picture.png",
              null,
              null),
          new VocabularyModule("5", " ", List.of()),
          new LinkModule("6", "https://example.org", null));

  @Test
  void readsTheSentencesWithTheRightAnswers() {
    assertThat(LessonText.sentences(MODULES))
        .containsExactly("Read this.", "She went to the .", "Which one?", "Right");
  }

  @Test
  void readsTheHeadings() {
    assertThat(LessonText.headings(MODULES)).containsExactly("Warm-up");
  }
}
