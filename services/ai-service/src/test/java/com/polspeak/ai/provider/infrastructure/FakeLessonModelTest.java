package com.polspeak.ai.provider.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import com.polspeak.ai.quality.TestLexicon;
import com.polspeak.ai.quality.domain.CheckKind;
import com.polspeak.ai.quality.domain.Draft;
import com.polspeak.ai.quality.domain.LevelCheck;
import com.polspeak.ai.quality.domain.QualityGate;
import com.polspeak.ai.quality.domain.Rejection;
import com.polspeak.ai.quality.domain.SafetyCheck;
import com.polspeak.ai.quality.domain.StructureCheck;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import tools.jackson.databind.json.JsonMapper;

class FakeLessonModelTest {

  private static final List<ModuleType> ALL = List.of(ModuleType.values());

  private final FakeLessonModel model = new FakeLessonModel(JsonMapper.builder().build());
  private final QualityGate gate =
      new QualityGate(
          List.of(
              new StructureCheck(),
              new SafetyCheck(),
              new LevelCheck(TestLexicon.ESTIMATOR, 1.0, 0.35)));

  @ParameterizedTest
  @EnumSource(CefrLevel.class)
  void everyLessonPassesTheChecks(CefrLevel level) {
    for (int topic = 0; topic < 8; topic++) {
      assertThat(check(level, ALL, ask(level, ALL, "Topic " + topic, null))).isEmpty();
      for (ModuleType type : ALL) {
        List<ModuleType> one = List.of(type);
        assertThat(check(level, one, ask(level, one, "Topic " + topic, null)))
            .as("%s %s", level, type)
            .isEmpty();
      }
    }
  }

  @ParameterizedTest
  @EnumSource(CefrLevel.class)
  void exercisesWithoutAPassagePassTheChecks(CefrLevel level) {
    var types = ALL.stream().filter(t -> t != ModuleType.TEXT).toList();

    assertThat(check(level, types, ask(level, types, "Food", null))).isEmpty();
  }

  @Test
  void anotherTopicGivesAnotherLesson() {
    var one = ask(CefrLevel.B1, ALL, "Food", null).content();
    var other = ask(CefrLevel.B1, ALL, "Travel", null).content();

    assertThat(one).isNotEqualTo(other);
    assertThat(ask(CefrLevel.B1, ALL, "Food", null).content()).isEqualTo(one);
  }

  @Test
  void theTwoCorrectMarkerBreaksOnlyTheFirstAttempt() {
    var first = prompt(CefrLevel.B1, ALL, "Food", FakeLessonModel.TWO_CORRECT);

    assertThat(check(CefrLevel.B1, ALL, model.generate(first)))
        .map(Rejection::check)
        .contains(CheckKind.STRUCTURE);
    assertThat(check(CefrLevel.B1, ALL, model.generate(first.again(2, "two")))).isEmpty();
  }

  @Test
  void theOtherMarkersBreakEveryAttempt() {
    var broken = prompt(CefrLevel.B1, ALL, "Food", FakeLessonModel.ALWAYS_BROKEN);
    assertThat(check(CefrLevel.B1, ALL, model.generate(broken.again(3, "x")))).isPresent();

    var hard = ask(CefrLevel.A2, ALL, "Food", FakeLessonModel.TOO_HARD);
    assertThat(check(CefrLevel.A2, ALL, hard)).map(Rejection::check).contains(CheckKind.LEVEL);

    assertThatThrownBy(() -> ask(CefrLevel.A2, ALL, "Food", FakeLessonModel.DOWN))
        .isInstanceOf(ProviderUnavailableException.class);
  }

  private Optional<Rejection> check(CefrLevel level, List<ModuleType> types, ModelReply reply) {
    return gate.check(new Draft(reply.content().modules(), level, types), _ -> {});
  }

  private ModelReply ask(CefrLevel level, List<ModuleType> types, String topic, String note) {
    return model.generate(prompt(level, types, topic, note));
  }

  private static LessonPrompt prompt(
      CefrLevel level, List<ModuleType> types, String topic, String note) {
    return LessonPrompt.lesson(level, types, topic, List.of(), note, 4000);
  }
}
