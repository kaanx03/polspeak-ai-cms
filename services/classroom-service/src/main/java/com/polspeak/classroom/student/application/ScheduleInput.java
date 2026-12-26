package com.polspeak.classroom.student.application;

import com.polspeak.classroom.api.model.RecurringScheduleDto;
import com.polspeak.classroom.student.domain.RecurringSchedule;
import java.time.DayOfWeek;
import java.time.LocalTime;
import org.jspecify.annotations.Nullable;

/** Reads the weekly time of a request. */
final class ScheduleInput {

  private ScheduleInput() {}

  static @Nullable RecurringSchedule read(@Nullable RecurringScheduleDto sent) {
    if (sent == null) {
      return null;
    }
    return new RecurringSchedule(
        DayOfWeek.valueOf(sent.getDay().name()),
        LocalTime.parse(sent.getStartTime()),
        LocalTime.parse(sent.getEndTime()),
        sent.getTimeZone());
  }
}
