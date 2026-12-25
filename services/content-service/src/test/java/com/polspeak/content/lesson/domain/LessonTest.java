package com.polspeak.content.lesson.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.module.LessonModule;
import com.polspeak.content.lesson.domain.module.QuizModule;
import com.polspeak.content.lesson.domain.module.SectionModule;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LessonTest {

  private static final Instant NOW = Instant.parse("2027-01-01T10:00:00Z");
  private static final LessonModule SECTION = new SectionModule("s", "Start");

  private static LessonContent content(LessonModule... modules) {
    return new LessonContent(CefrLevel.B1, "Title", "", null, List.of(modules));
  }

  private static Lesson draft(LessonModule... modules) {
    return Lesson.draft(UUID.randomUUID(), content(modules), 0, NOW);
  }

  private static QuizModule openQuiz() {
    return new QuizModule("q", "Which?", List.of(), null, null, null, null);
  }

  @Test
  void anIncompleteLessonIsNotPublished() {
    var lesson = draft(SECTION, openQuiz());

    assertThatThrownBy(() -> lesson.publish(NOW))
        .isInstanceOf(LessonContentException.class)
        .hasMessageStartingWith("Module 2 (quiz): ");
    assertThat(lesson.status()).isEqualTo(LessonStatus.DRAFT);
  }

  @Test
  void aLessonWithoutModulesIsNotPublished() {
    assertThatThrownBy(() -> draft().publish(NOW)).isInstanceOf(LessonContentException.class);
  }

  @Test
  void aPublishedLessonMustStayComplete() {
    var lesson = draft(SECTION);
    lesson.publish(NOW);

    assertThatThrownBy(() -> lesson.change(content(openQuiz()), NOW))
        .isInstanceOf(LessonContentException.class);
    assertThat(lesson.modules()).containsExactly(SECTION);
  }

  @Test
  void publishingAndUnpublishingNeedTheRightState() {
    var lesson = draft(SECTION);
    assertThatThrownBy(() -> lesson.unpublish(NOW)).isInstanceOf(LessonStateException.class);
    lesson.publish(NOW);
    assertThatThrownBy(() -> lesson.publish(NOW)).isInstanceOf(LessonStateException.class);
    lesson.unpublish(NOW);
    assertThat(lesson.status()).isEqualTo(LessonStatus.DRAFT);
  }

  @Test
  void moduleIdsAreUnique() {
    assertThatThrownBy(() -> draft(SECTION, SECTION))
        .isInstanceOfSatisfying(
            LessonContentException.class,
            e -> {
              assertThat(e.problems()).hasSize(1);
              assertThat(e.problems().getFirst().position()).isEqualTo(2);
              assertThat(e.problems().getFirst().field()).isEqualTo("id");
            });
  }

  @Test
  void anOlderVersionIsRefused() {
    var lesson = draft(SECTION);
    lesson.requireVersion(0);
    assertThatThrownBy(() -> lesson.requireVersion(1)).isInstanceOf(LessonStateException.class);
  }

  @Test
  void theOriginSaysWhoWroteIt() {
    var job = UUID.randomUUID();
    var generated = Lesson.aiDraft(UUID.randomUUID(), content(SECTION), job, 0, NOW);

    assertThat(draft().origin()).isEqualTo(LessonOrigin.MANUAL);
    assertThat(generated.origin()).isEqualTo(LessonOrigin.AI);
    assertThat(generated.sourceJobId()).isEqualTo(job);
  }
}
