package com.polspeak.classroom.schedule.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** An appointment, single or weekly, with a student or a group. */
@Entity
@Table(name = "scheduled_lessons")
public class ScheduledLesson {

  @Id private UUID id;
  private UUID ownerId;
  private @Nullable UUID studentId;
  private @Nullable UUID groupId;
  private String title;
  private @Nullable String notes;
  private LocalDate firstDate;
  private LocalTime startTime;
  private LocalTime endTime;
  private String timeZone;

  @Enumerated(EnumType.STRING)
  @Column(name = "lesson_type")
  private LessonType type;

  @Enumerated(EnumType.STRING)
  @Column(name = "repeat_rule")
  private Repeat repeat;

  private @Nullable LocalDate repeatUntil;
  private Instant createdAt;
  private Instant updatedAt;
  @Version private Integer version;

  protected ScheduledLesson() {}

  public ScheduledLesson(UUID id, UUID ownerId, Attendee attendee, Instant now) {
    this.id = id;
    this.ownerId = ownerId;
    this.studentId = attendee.studentId();
    this.groupId = attendee.groupId();
    this.createdAt = now;
    this.updatedAt = now;
  }

  /** What can be changed about a lesson. */
  public record Details(
      String title,
      @Nullable String notes,
      LocalDate date,
      LocalTime startTime,
      LocalTime endTime,
      String timeZone,
      LessonType type,
      Repeat repeat,
      @Nullable LocalDate repeatUntil) {}

  /** Sets everything at once, so that the rules are checked against the result. */
  public void describe(Details details, Instant now) {
    if (!ZoneId.getAvailableZoneIds().contains(details.timeZone())) {
      throw new InvalidScheduleException("This time zone is not known.");
    }
    if (details.repeat() == Repeat.NONE && details.repeatUntil() != null) {
      throw new InvalidScheduleException("Only a weekly lesson can have a last date.");
    }
    var times =
        new WeeklyRecurrence(
            details.date(),
            details.startTime(),
            details.endTime(),
            ZoneId.of(details.timeZone()),
            details.repeatUntil());
    title = details.title().strip();
    notes = details.notes();
    firstDate = times.first();
    startTime = times.start();
    endTime = times.end();
    timeZone = details.timeZone();
    type = details.type();
    repeat = details.repeat();
    repeatUntil = details.repeatUntil();
    updatedAt = now;
  }

  public Details details() {
    return new Details(
        title, notes, firstDate, startTime, endTime, timeZone, type, repeat, repeatUntil);
  }

  public LessonPlan plan() {
    var times =
        new WeeklyRecurrence(
            firstDate,
            startTime,
            endTime,
            ZoneId.of(timeZone),
            repeat == Repeat.WEEKLY ? repeatUntil : firstDate);
    return new LessonPlan(
        id,
        attendee(),
        title,
        notes,
        times,
        type,
        repeat,
        LessonSource.MANUAL,
        createdAt,
        updatedAt);
  }

  public Attendee attendee() {
    return new Attendee(studentId, groupId);
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }
}
