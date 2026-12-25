package com.polspeak.classroom.student.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StudentTest {

  private static final Instant NOW = Instant.parse("2027-01-10T12:00:00Z");

  private static Student student(String name) {
    return new Student(UUID.randomUUID(), UUID.randomUUID(), name, CefrLevel.B1, NOW);
  }

  @Test
  void initialsComeFromTheFirstTwoWordsOfTheName() {
    assertThat(student("  ada  lovelace king ").getInitials()).isEqualTo("AL");
    assertThat(student("ada").getInitials()).isEqualTo("A");
  }

  @Test
  void hasAtMostOneLogin() {
    Student student = student("Ada Lovelace");
    student.linkLogin(UUID.randomUUID(), NOW);

    assertThatThrownBy(() -> student.linkLogin(UUID.randomUUID(), NOW))
        .isInstanceOf(LoginExistsException.class);
  }

  @Test
  void aWeeklyTimeEndsAfterItStarts() {
    assertThatThrownBy(() -> time(LocalTime.of(10, 0), LocalTime.of(9, 0), "UTC"))
        .isInstanceOf(InvalidStudentException.class);
  }

  @Test
  void aWeeklyTimeNeedsAKnownTimeZone() {
    assertThatThrownBy(() -> time(LocalTime.of(9, 0), LocalTime.of(10, 0), "Moon/Base"))
        .isInstanceOf(InvalidStudentException.class);
  }

  @Test
  void theDurationIsCountedInMinutes() {
    assertThat(time(LocalTime.of(9, 0), LocalTime.of(10, 30), "UTC").durationMinutes())
        .isEqualTo(90);
  }

  private static RecurringSchedule time(LocalTime start, LocalTime end, String zone) {
    return new RecurringSchedule(DayOfWeek.MONDAY, start, end, zone);
  }
}
