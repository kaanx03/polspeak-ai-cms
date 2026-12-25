package com.polspeak.classroom.schedule.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class WeeklyRecurrenceTest {

  private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
  private static final LocalDate MONDAY = LocalDate.parse("2027-03-15");

  private static WeeklyRecurrence mondays(LocalDate until) {
    return new WeeklyRecurrence(
        MONDAY, LocalTime.of(17, 0), LocalTime.of(18, 0), WARSAW, until);
  }

  @Test
  void keepsTheLocalTimeWhenTheClockChanges() {
    var slots = mondays(null).between(MONDAY, LocalDate.parse("2027-04-05"));

    assertThat(slots)
        .extracting(WeeklyRecurrence.Slot::startsAt)
        .containsExactly(
            Instant.parse("2027-03-15T16:00:00Z"),
            Instant.parse("2027-03-22T16:00:00Z"),
            Instant.parse("2027-03-29T15:00:00Z"),
            Instant.parse("2027-04-05T15:00:00Z"));
  }

  @Test
  void startsAtTheFirstDateOfTheRuleWithinTheRange() {
    var slots =
        mondays(null).between(LocalDate.parse("2027-03-16"), LocalDate.parse("2027-03-29"));

    assertThat(slots)
        .extracting(WeeklyRecurrence.Slot::date)
        .containsExactly(LocalDate.parse("2027-03-22"), LocalDate.parse("2027-03-29"));
  }

  @Test
  void hasNoDatesBeforeItsFirstOrAfterItsLast() {
    var slots =
        mondays(LocalDate.parse("2027-03-28"))
            .between(LocalDate.parse("2027-01-01"), LocalDate.parse("2027-12-31"));

    assertThat(slots)
        .extracting(WeeklyRecurrence.Slot::date)
        .containsExactly(MONDAY, LocalDate.parse("2027-03-22"));
  }

  @Test
  void aLessonKeepsItsLengthWhenItsStartIsSkippedByTheClock() {
    var night =
        new WeeklyRecurrence(
            LocalDate.parse("2027-03-28"),
            LocalTime.of(2, 30),
            LocalTime.of(3, 0),
            WARSAW,
            null);

    var slot = night.between(night.first(), night.first()).getFirst();

    assertThat(Duration.between(slot.startsAt(), slot.endsAt()))
        .isEqualTo(Duration.ofMinutes(30));
  }

  @Test
  void theEndHasToBeAfterTheStart() {
    assertThatThrownBy(
            () ->
                new WeeklyRecurrence(
                    MONDAY, LocalTime.of(17, 0), LocalTime.of(17, 0), WARSAW, null))
        .isInstanceOf(InvalidScheduleException.class);
  }

  @Test
  void theLastDateCannotBeBeforeTheFirst() {
    assertThatThrownBy(() -> mondays(MONDAY.minusDays(1)))
        .isInstanceOf(InvalidScheduleException.class);
  }
}
