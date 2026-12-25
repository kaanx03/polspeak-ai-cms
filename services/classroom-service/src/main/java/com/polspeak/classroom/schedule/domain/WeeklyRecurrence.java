package com.polspeak.classroom.schedule.domain;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A lesson that repeats every week from its first date, at the same local time of its time zone.
 * A single lesson is a rule whose last date is its first one.
 *
 * @param until last possible date, or {@code null} for no end
 */
public record WeeklyRecurrence(
    LocalDate first, LocalTime start, LocalTime end, ZoneId zone, @Nullable LocalDate until) {

  public WeeklyRecurrence {
    if (!end.isAfter(start)) {
      throw new InvalidScheduleException("The end time has to be after the start time.");
    }
    if (until != null && until.isBefore(first)) {
      throw new InvalidScheduleException("The lesson cannot end before its first date.");
    }
  }

  /** One date of the rule with its moments in time. */
  public record Slot(LocalDate date, Instant startsAt, Instant endsAt) {}

  /** The dates between two days, both included. */
  public List<Slot> between(LocalDate from, LocalDate to) {
    var slots = new ArrayList<Slot>();
    LocalDate date = first;
    if (date.isBefore(from)) {
      long weeks = (from.toEpochDay() - date.toEpochDay() + 6) / 7;
      date = date.plusWeeks(weeks);
    }
    LocalDate last = until != null && until.isBefore(to) ? until : to;
    for (; !date.isAfter(last); date = date.plusWeeks(1)) {
      slots.add(slot(date));
    }
    return slots;
  }

  /** The lesson keeps its length, also when the clock changes while it runs. */
  private Slot slot(LocalDate date) {
    Instant startsAt = ZonedDateTime.of(date, start, zone).toInstant();
    return new Slot(date, startsAt, startsAt.plus(Duration.between(start, end)));
  }
}
