package com.polspeak.classroom.schedule.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;
import net.jqwik.api.constraints.IntRange;

class WeeklyRecurrenceProperties {

  @Property
  void everyDateKeepsTheWeekdayAndTheLocalTime(
      @ForAll @IntRange(min = 0, max = 3000) int firstDay,
      @ForAll @IntRange(min = 5, max = 21) int hour,
      @ForAll @IntRange(min = 0, max = 400) int after,
      @ForAll("zones") ZoneId zone) {
    LocalDate first = LocalDate.parse("2025-01-01").plusDays(firstDay);
    LocalTime start = LocalTime.of(hour, 0);
    var rule = new WeeklyRecurrence(first, start, start.plusHours(1), zone, null);

    var slots = rule.between(first.plusDays(after), first.plusDays(after + 366L));

    assertThat(slots).hasSizeBetween(52, 53);
    assertThat(slots)
        .allSatisfy(
            slot -> {
              var local = ZonedDateTime.ofInstant(slot.startsAt(), zone);
              assertThat(local.toLocalDate()).isEqualTo(slot.date());
              assertThat(local.getDayOfWeek()).isEqualTo(first.getDayOfWeek());
              assertThat(local.toLocalTime()).isEqualTo(start);
            });
  }

  @Provide
  Arbitrary<ZoneId> zones() {
    return Arbitraries.of(
            "UTC", "Europe/Warsaw", "America/New_York", "Australia/Lord_Howe", "Asia/Kolkata")
        .map(ZoneId::of);
  }
}
