package com.polspeak.classroom.schedule.application;

import com.polspeak.classroom.api.model.ScheduledLessonUpdateDto;
import com.polspeak.classroom.schedule.domain.LessonType;
import com.polspeak.classroom.schedule.domain.Repeat;
import com.polspeak.classroom.schedule.domain.ScheduledLesson;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Changes the whole series of a weekly lesson. */
@Service
public class UpdateScheduledLessonUseCase {

  private final LessonLookup lookup;
  private final LessonCalendar calendar;
  private final Clock clock;

  UpdateScheduledLessonUseCase(LessonLookup lookup, LessonCalendar calendar, Clock clock) {
    this.lookup = lookup;
    this.calendar = calendar;
    this.clock = clock;
  }

  @Transactional
  public CalendarLesson update(UUID ownerId, UUID lessonId, ScheduledLessonUpdateDto sent) {
    ScheduledLesson lesson = lookup.changeable(ownerId, lessonId);
    var old = lesson.details();
    Repeat repeat =
        sent.getRepeat() == null ? old.repeat() : Repeat.valueOf(sent.getRepeat().name());
    LocalDate keptUntil = repeat == Repeat.WEEKLY ? old.repeatUntil() : null;
    var changed =
        new ScheduledLesson.Details(
            sent.getTitle() == null ? old.title() : sent.getTitle(),
            sent.getNotes().isPresent() ? sent.getNotes().get() : old.notes(),
            sent.getDate() == null ? old.date() : sent.getDate(),
            sent.getStartTime() == null ? old.startTime() : LocalTime.parse(sent.getStartTime()),
            sent.getEndTime() == null ? old.endTime() : LocalTime.parse(sent.getEndTime()),
            sent.getTimeZone() == null ? old.timeZone() : sent.getTimeZone(),
            sent.getType() == null ? old.type() : LessonType.valueOf(sent.getType().name()),
            repeat,
            sent.getRepeatUntil().isPresent() ? sent.getRepeatUntil().get() : keptUntil);
    lesson.describe(changed, clock.instant());
    return calendar.between(ownerId, changed.date(), changed.date()).stream()
        .filter(l -> l.plan().id().equals(lessonId))
        .findFirst()
        .orElseThrow();
  }
}
