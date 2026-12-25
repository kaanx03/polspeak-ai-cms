package com.polspeak.content.lesson.domain.module;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

public class ModuleRulesTest {

  private static final String WEB = "https://example.org/a";

  private static List<String> draft(LessonModule module) {
    var findings = new Findings();
    module.checkDraft(findings);
    return findings.list().stream().map(Findings.Finding::field).toList();
  }

  private static List<String> complete(LessonModule module) {
    var findings = new Findings();
    module.checkComplete(findings);
    return findings.list().stream().map(Findings.Finding::field).toList();
  }

  static List<LessonModule> empty() {
    return List.of(
        new SectionModule("m", null),
        new TextModule("m", null, null),
        new FillInBlankModule("m", null, null),
        new InlineChoiceModule("m", null, null),
        new QuizModule("m", null, null, null, null, null, null),
        new TrueFalseModule("m", null, null),
        new MatchingModule("m", null, null),
        new VocabularyModule("m", null, null),
        new ImageChoiceModule("m", null, null),
        new ImageModule("m", null),
        new AudioModule("m", null, null),
        new PdfModule("m", null, null),
        new YoutubeModule("m", null, null),
        new LinkModule("m", null, null),
        new WordwallModule("m", null),
        new MiroModule("m", null),
        new QuizletModule("m", null),
        new GeniallyModule("m", null),
        new BaamboozleModule("m", null));
  }

  public static List<LessonModule> complete() {
    return List.of(
        new SectionModule("m", "Warm up"),
        new TextModule("m", "Read this.", "#ffeecc"),
        new FillInBlankModule(
            "m", "I {{1}} here.", List.of(new FillInBlankModule.Blank("1", "am", null))),
        new InlineChoiceModule(
            "m",
            null,
            List.of(
                new InlineChoiceModule.Sentence(
                    "1",
                    "She {{1}}.",
                    List.of(new InlineChoiceModule.Blank("1", List.of("is", "are"), "is"))))),
        new QuizModule(
            "m",
            "Which?",
            List.of(
                new QuizModule.Option("a", "this", true),
                new QuizModule.Option("b", "that", false)),
            null,
            null,
            null,
            null),
        new TrueFalseModule(
            "m", null, List.of(new TrueFalseModule.Statement("1", "Water is wet.", true))),
        new MatchingModule(
            "m",
            MatchingType.WORD_DEFINITION,
            List.of(
                new MatchingModule.Pair("1", "big", "large", null),
                new MatchingModule.Pair("2", "small", "little", null))),
        new VocabularyModule(
            "m",
            null,
            List.of(new VocabularyModule.Item("1", "cat", "an animal", null, null, null, null))),
        new ImageChoiceModule(
            "m",
            null,
            List.of(new ImageChoiceModule.Item("1", WEB, null, List.of("cat", "dog"), "cat"))),
        new ImageModule("m", List.of(new ImageModule.Item("1", WEB, null, null, null))),
        new AudioModule("m", null, List.of(new AudioModule.Item("1", WEB, null, null))),
        new PdfModule("m", "/api/v1/media/files/a.pdf", null),
        new YoutubeModule("m", "https://youtu.be/x", null),
        new LinkModule("m", WEB, 400),
        new WordwallModule("m", "https://wordwall.net/embed/1"),
        new MiroModule("m", "https://miro.com/app/1"),
        new QuizletModule("m", "https://quizlet.com/1/embed"),
        new GeniallyModule("m", "https://view.genial.ly/1"),
        new BaamboozleModule("m", "https://baamboozle.com/game/1"));
  }

  @ParameterizedTest
  @MethodSource("empty")
  void anEmptyModuleIsAValidDraft(LessonModule module) {
    assertThat(draft(module)).isEmpty();
  }

  @ParameterizedTest
  @MethodSource("empty")
  void anEmptyModuleIsNotComplete(LessonModule module) {
    assertThat(complete(module)).isNotEmpty();
  }

  @ParameterizedTest
  @MethodSource("complete")
  void aFilledModulePassesBothChecks(LessonModule module) {
    assertThat(draft(module)).isEmpty();
    assertThat(complete(module)).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"<b>bold</b>", "a <script>x()</script>", "<img src=x onerror=a>", "<!--"})
  void htmlIsRefused(String text) {
    assertThat(draft(new TextModule("m", text, null))).containsExactly("text");
  }

  @ParameterizedTest
  @ValueSource(strings = {"<subject> + <verb>", "2 < 3 and 5 > 4", "I <3 English", "**bold**"})
  void grammarPatternsAndMarkupAreNotHtml(String text) {
    assertThat(draft(new TextModule("m", text, null))).isEmpty();
  }

  @Nested
  class Gaps {

    private FillInBlankModule gaps(String text, String... answers) {
      var blanks = new java.util.ArrayList<FillInBlankModule.Blank>();
      for (String answer : answers) {
        blanks.add(new FillInBlankModule.Blank("b" + blanks.size(), answer, null));
      }
      return new FillInBlankModule("m", text, blanks);
    }

    @Test
    void aBlankWithoutAnswerIsRefusedAlreadyInADraft() {
      assertThat(draft(gaps("I {{1}}.", ""))).containsExactly("blanks[0].answer");
    }

    @ParameterizedTest
    @ValueSource(strings = {"no gap", "{{1}} {{2}} {{3}}", "{{1}} {{1}}", "{{2}} {{3}}"})
    void placeholdersMustMatchTheBlanksOneToOne(String text) {
      assertThat(draft(gaps(text, "a", "b"))).containsExactly("text");
    }

    @Test
    void placeholdersMayComeInAnyOrder() {
      assertThat(draft(gaps("{{2}} then {{1}}", "a", "b"))).isEmpty();
    }
  }

  @Nested
  class Choices {

    private QuizModule quiz(QuizModule.Option... options) {
      return new QuizModule("m", "Which?", List.of(options), null, null, null, null);
    }

    @Test
    void twoCorrectOptionsAreRefusedAlreadyInADraft() {
      assertThat(
              draft(
                  quiz(
                      new QuizModule.Option("a", "x", true),
                      new QuizModule.Option("b", "y", true))))
          .containsExactly("options");
    }

    @Test
    void noCorrectOptionIsOnlyIncomplete() {
      var module =
          quiz(new QuizModule.Option("a", "x", false), new QuizModule.Option("b", "y", false));
      assertThat(draft(module)).isEmpty();
      assertThat(complete(module)).containsExactly("options");
    }

    @Test
    void repeatedOptionsAndIdsAreRefused() {
      assertThat(
              draft(
                  quiz(
                      new QuizModule.Option("a", "x", false),
                      new QuizModule.Option("a", "x ", false))))
          .containsExactly("options", "options");
    }

    @Test
    void theCorrectOptionMustBeOneOfTheOptions() {
      var item = new ImageChoiceModule.Item("1", null, null, List.of("cat"), "dog");
      assertThat(draft(new ImageChoiceModule("m", null, List.of(item))))
          .containsExactly("items[0].options");
    }
  }

  @Test
  void aForbiddenAddressIsRefusedAlreadyInADraft() {
    assertThat(draft(new MiroModule("m", "https://example.org/board"))).containsExactly("url");
    assertThat(draft(new LinkModule("m", "javascript:alert(1)", null))).containsExactly("url");
    assertThat(draft(new PdfModule("m", "data:application/pdf,x", null))).containsExactly("url");
  }
}
