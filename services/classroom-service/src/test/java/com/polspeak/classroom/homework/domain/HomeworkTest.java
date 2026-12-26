package com.polspeak.classroom.homework.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HomeworkTest {

  private static final Instant NOW = Instant.parse("2027-01-10T12:00:00Z");
  private static final List<Attachment> FILES =
      List.of(new Attachment("essay.pdf", "/files/essay.pdf"));

  private final Homework homework =
      new Homework(
          UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "Essay", HomeworkType.FILE, NOW);

  @Test
  void aNewDueDateGetsItsOwnReminder() {
    homework.changeDueDate(LocalDate.of(2027, 1, 11));
    homework.markReminderSent(NOW);

    homework.changeDueDate(LocalDate.of(2027, 1, 11));
    assertThat(homework.getReminderSentAt()).isEqualTo(NOW);

    homework.changeDueDate(LocalDate.of(2027, 1, 20));
    assertThat(homework.getReminderSentAt()).isNull();
  }

  @Test
  void isPendingAtFirst() {
    assertThat(homework.getStatus()).isEqualTo(HomeworkStatus.PENDING);
  }

  @Test
  void handingInKeepsFilesAndNote() {
    homework.submit(FILES, "Done", NOW);

    assertThat(homework.getStatus()).isEqualTo(HomeworkStatus.SUBMITTED);
    assertThat(homework.getStudentFiles()).isEqualTo(FILES);
    assertThat(homework.getStudentNote()).isEqualTo("Done");
    assertThat(homework.getSubmittedAt()).isEqualTo(NOW);
  }

  @Test
  void handingInAgainReplacesTheSubmission() {
    homework.submit(FILES, "First", NOW);
    homework.submit(List.of(), "Second", NOW);

    assertThat(homework.getStudentFiles()).isEmpty();
    assertThat(homework.getStudentNote()).isEqualTo("Second");
  }

  @Test
  void handingInNeedsAFileOrANote() {
    assertThatThrownBy(() -> homework.submit(List.of(), "  ", NOW))
        .isInstanceOf(EmptySubmissionException.class);
  }

  @Test
  void withdrawingMakesItPendingAgain() {
    homework.submit(FILES, "Done", NOW);

    homework.withdraw();

    assertThat(homework.getStatus()).isEqualTo(HomeworkStatus.PENDING);
    assertThat(homework.getStudentFiles()).isEmpty();
    assertThat(homework.getStudentNote()).isNull();
    assertThat(homework.getSubmittedAt()).isNull();
  }

  @Test
  void nothingCanBeWithdrawnIfNothingIsHandedIn() {
    assertThatThrownBy(homework::withdraw).isInstanceOf(HomeworkStateException.class);
  }

  @Test
  void onlyHandedInHomeworkCanBeGraded() {
    assertThatThrownBy(() -> homework.grade("5")).isInstanceOf(HomeworkStateException.class);
  }

  @Test
  void aGradeCanBeCorrected() {
    homework.submit(FILES, null, NOW);
    homework.grade("4");
    homework.grade("5");

    assertThat(homework.getStatus()).isEqualTo(HomeworkStatus.GRADED);
    assertThat(homework.getGrade()).isEqualTo("5");
  }

  @Test
  void gradedHomeworkCannotBeHandedInAgainOrWithdrawn() {
    homework.submit(FILES, null, NOW);
    homework.grade("4");

    assertThatThrownBy(() -> homework.submit(FILES, null, NOW))
        .isInstanceOf(HomeworkStateException.class);
    assertThatThrownBy(homework::withdraw).isInstanceOf(HomeworkStateException.class);
  }

  @Test
  void isLateOnlyAfterTheDueDateAndWhileNotHandedIn() {
    LocalDate due = LocalDate.parse("2027-01-15");
    homework.changeDueDate(due);

    assertThat(homework.isLate(due)).isFalse();
    assertThat(homework.isLate(due.plusDays(1))).isTrue();
    homework.submit(FILES, null, NOW);
    assertThat(homework.isLate(due.plusDays(1))).isFalse();
  }

  @Test
  void isNeverLateWithoutADueDate() {
    assertThat(homework.isLate(LocalDate.parse("2030-01-01"))).isFalse();
  }
}
