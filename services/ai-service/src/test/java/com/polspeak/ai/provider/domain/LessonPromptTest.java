package com.polspeak.ai.provider.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.module.domain.QuizModule;
import java.util.List;
import org.junit.jupiter.api.Test;

class LessonPromptTest {

  @Test
  void contactDetailsAreRemovedFromTheNote() {
    var prompt =
        LessonPrompt.lesson(
            CefrLevel.B1,
            List.of(ModuleType.TEXT),
            "Food",
            List.of(),
            "Write to someone@example.org or call +48 601 234 567, unit 12.",
            100);

    assertThat(prompt.note()).isEqualTo("Write to [removed] or call [removed], unit 12.");
  }

  @Test
  void anEarlierModuleTravelsWithoutItsIdsAndFiles() {
    var quiz =
        new QuizModule(
            "3f6a0c1e",
            "Where?",
            List.of(new QuizModule.Option("9b2d", "Here", true)),
            "/media/a.png",
            "a.png",
            null,
            null);

    var prompt =
        LessonPrompt.block(
            LessonPrompt.Task.REGENERATE, CefrLevel.B1, ModuleType.QUIZ, null, quiz, 100);

    assertThat(prompt.module().visibleText()).containsExactly("Where?", "Here");
    assertThat(prompt.module().id()).isEqualTo("module");
    assertThat(((QuizModule) prompt.module()).options().getFirst().id()).isEqualTo("1");
  }
}
