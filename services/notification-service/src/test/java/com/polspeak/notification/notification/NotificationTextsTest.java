package com.polspeak.notification.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationTextsTest {

  private final UUID id = UUID.randomUUID();

  @Test
  void homeworkNamesItsDueDate() {
    NotificationContent content =
        NotificationTexts.homeworkAssigned(id, "Past tense", LocalDate.of(2027, 1, 20));

    assertThat(content.text())
        .isEqualTo("You have new homework: \"Past tense\". It is due on 20 January 2027.");
    assertThat(content.link()).isEqualTo("/student/homework/" + id);
  }

  @Test
  void homeworkWithoutGradeSaysOnlyThatItWasGraded() {
    assertThat(NotificationTexts.homeworkGraded(id, "Past tense", null).text())
        .isEqualTo("Your homework \"Past tense\" was graded.");
  }

  @Test
  void aDraftLinksToItsEditor() {
    assertThat(NotificationTexts.draftCreated(id, "Travel", "B1").link())
        .isEqualTo("/lessons/B1/" + id + "/edit");
  }

  @Test
  void aWeeklyLessonSaysWhenItStarts() {
    NotificationContent content =
        NotificationTexts.lessonScheduled(
            "Conversation", LocalDate.of(2027, 1, 4), "17:00", "Europe/Warsaw", true);

    assertThat(content.text())
        .isEqualTo(
            "\"Conversation\" is scheduled every week from 4 January 2027 at 17:00"
                + " (Europe/Warsaw).");
  }

  @Test
  void theWelcomeLeadsStudentsAndTeachersToTheirOwnPages() {
    assertThat(NotificationTexts.welcome("STUDENT").link()).isEqualTo("/student");
    assertThat(NotificationTexts.welcome("TEACHER").link()).isEqualTo("/dashboard");
  }

  @Test
  void longInputStaysWithinTheLimitsOfTheApi() {
    NotificationContent content =
        NotificationTexts.generationFailed("t".repeat(5_000), "r".repeat(5_000));

    assertThat(content.text()).hasSizeLessThanOrEqualTo(1000).endsWith("…");
  }
}
