package com.polspeak.ai.quality.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.FillInBlankModule;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.module.domain.QuizModule;
import com.polspeak.ai.module.domain.TextModule;
import com.polspeak.ai.quality.TestLexicon;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class QualityGateTest {

  private final QualityGate gate =
      new QualityGate(
          List.of(
              new StructureCheck(),
              new SafetyCheck(),
              new LevelCheck(TestLexicon.ESTIMATOR, 1.0, 0.35),
              new SimilarityCheck((_, text) ->
                  text.contains("again")
                      ? Optional.of(new ExistingLessons.Duplicate("My cat", 0.724))
                      : Optional.empty())));

  @Test
  void runsTheChecksInOrder() {
    List<CheckKind> started = new ArrayList<>();

    var rejection = gate.check(draft(text("The cat is in the house.")), started::add);

    assertThat(rejection).isEmpty();
    assertThat(started).containsExactly(CheckKind.values());
  }

  @Test
  void stopsAtTheFirstFailure() {
    List<CheckKind> started = new ArrayList<>();

    var rejection = gate.check(draft(text("")), started::add);

    assertThat(rejection).map(Rejection::check).contains(CheckKind.STRUCTURE);
    assertThat(started).containsExactly(CheckKind.STRUCTURE);
  }

  @Test
  void rejectsAQuizWithTwoCorrectOptions() {
    var quiz =
        new QuizModule(
            "q",
            "Where is the cat?",
            List.of(
                new QuizModule.Option("1", "Here", true),
                new QuizModule.Option("2", "There", true)));

    assertThat(reason(quiz)).contains("exactly one correct option");
  }

  @Test
  void rejectsGapsThatDoNotMatchTheAnswers() {
    var gaps =
        new FillInBlankModule(
            "f",
            "A {{1}} and a {{2}}.",
            List.of(new FillInBlankModule.Blank("1", "cat", List.of())));

    assertThat(reason(gaps)).contains("do not match");
  }

  @Test
  void repairsRepeatedOptionsAndExtraSpaces() {
    var quiz =
        new QuizModule(
            "q",
            "Where   is the cat? ",
            List.of(
                new QuizModule.Option("1", "Here", false),
                new QuizModule.Option("2", "here ", true),
                new QuizModule.Option("3", "There", false)));

    var repaired = (QuizModule) quiz.repaired();

    assertThat(repaired.question()).isEqualTo("Where is the cat?");
    assertThat(repaired.options()).hasSize(2);
    assertThat(repaired.structureProblem()).isEmpty();
  }

  @Test
  void rejectsHtmlLinksAndOtherLanguages() {
    assertThat(reason(text("A <b>big</b> cat."))).contains("HTML");
    assertThat(reason(text("Read https://example.org today."))).contains("link");
    assertThat(reason(text("Кот сидит дома."))).contains("English");
    assertThat(reason(text("Kot siedzi w domu i pije mleko. ".repeat(6)))).contains("English");
    assertThat(reason(text("On idzie do domu, a my czytamy i to jest nudne. ".repeat(4))))
        .contains("English");
  }

  @Test
  void rejectsAPassageFarFromTheRequestedLevel() {
    String hard =
        ("The unprecedented proliferation of digital surveillance has provoked considerable"
                + " controversy among scholars, who contend that existing legislation is woefully"
                + " inadequate and that the public is insufficiently informed about it. ")
            .repeat(2);

    assertThat(reason(text(hard))).contains("but A1 was requested");
  }

  @Test
  void theHighestLevelHasNoUpperEnd() {
    String hardest =
        "existing legislation is woefully inadequate and scholars contend that such measures"
            + " constitute an indispensable safeguard against sophisticated threats ";
    TextModule passage = text(hardest.repeat(4) + ".");

    assertThat(TestLexicon.ESTIMATOR.estimate(passage.text()).orElseThrow().score())
        .isGreaterThan(7);
    assertThat(
            gate.check(
                new Draft(List.of(passage), CefrLevel.C2, List.of(ModuleType.TEXT)), _ -> {}))
        .isEmpty();
  }

  @Test
  void aLessonMustNotRepeatAnExistingOne() {
    var again = List.<LessonModule>of(text("The cat is in the house again."));
    var types = List.of(ModuleType.TEXT);

    assertThat(gate.check(new Draft(again, CefrLevel.A1, types, UUID.randomUUID()), _ -> {}))
        .contains(
            new Rejection(
                CheckKind.SIMILARITY, "The lesson nearly repeats \"My cat\" (72% the same)."));
    assertThat(gate.check(new Draft(again, CefrLevel.A1, types), _ -> {}))
        .as("a single exercise")
        .isEmpty();
  }

  private String reason(LessonModule module) {
    return gate.check(draft(module), _ -> {}).orElseThrow().reason();
  }

  private static TextModule text(String text) {
    return new TextModule("t", text, null);
  }

  private static Draft draft(LessonModule module) {
    return new Draft(List.of(module), CefrLevel.A1, List.<ModuleType>of(module.moduleType()));
  }
}
