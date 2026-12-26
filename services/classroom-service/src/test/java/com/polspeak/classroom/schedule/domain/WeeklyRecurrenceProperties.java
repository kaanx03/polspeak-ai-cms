package com.polspeak.classroom.schedule.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.SplittableRandom;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;

class WeeklyRecurrenceProperties {

  private static final List<String> ZONES =
      List.of("UTC", "Europe/Warsaw", "America/New_York", "Australia/Lord_Howe", "Asia/Kolkata");

  @RepeatedTest(1000)
  void everyDateKeepsTheWeekdayAndTheLocalTime(RepetitionInfo info) {
    var random = new SplittableRandom(info.getCurrentRepetition());
    LocalDate first = LocalDate.parse("2025-01-01").plusDays(random.nextInt(3001));
    LocalTime start = LocalTime.of(random.nextInt(5, 22), 0);
    int after = random.nextInt(401);
    ZoneId zone = ZoneId.of(ZONES.get(random.nextInt(ZONES.size())));
    var rule = new WeeklyRecurrence(first, start, start.plusHours(1), zone, null);

    var slots = rule.between(first.plusDays(after), first.plusDays(after + 366L));

    assertThat(slots).hasSizeBetween(52, 53);
    assertThat(slots)
        .allSatisfy(slot -> {
          var local = ZonedDateTime.ofInstant(slot.startsAt(), zone);
          assertThat(local.toLocalDate()).isEqualTo(slot.date());
          assertThat(local.getDayOfWeek()).isEqualTo(first.getDayOfWeek());
          assertThat(local.toLocalTime()).isEqualTo(start);
        });
  }
}
