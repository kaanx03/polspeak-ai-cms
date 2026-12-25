package com.polspeak.classroom.student.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;

/** The weekly time of a student or group, as local time of a time zone. */
@Embeddable
public record RecurringSchedule(
    @Enumerated(EnumType.STRING) @Column(name = "recurring_day") DayOfWeek day,
    @Column(name = "recurring_start") LocalTime startTime,
    @Column(name = "recurring_end") LocalTime endTime,
    @Column(name = "recurring_zone") String timeZone) {

  public RecurringSchedule {
    if (!endTime.isAfter(startTime)) {
      throw new InvalidStudentException("The end time has to be after the start time.");
    }
    if (!ZoneId.getAvailableZoneIds().contains(timeZone)) {
      throw new InvalidStudentException("This time zone is not known.");
    }
  }

  public int durationMinutes() {
    return Math.toIntExact(Duration.between(startTime, endTime).toMinutes());
  }
}
