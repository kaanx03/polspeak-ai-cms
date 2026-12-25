package com.polspeak.classroom.schedule.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A lesson that took place. */
@Entity
@Table(name = "lesson_history")
public class LessonHistoryEntry {

  @Id private UUID id;
  private UUID ownerId;
  private @Nullable UUID studentId;
  private @Nullable UUID groupId;
  private @Nullable UUID lessonId;

  @Column(name = "held_on")
  private LocalDate date;

  private String topic;
  private @Nullable LocalTime startTime;
  private @Nullable LocalTime endTime;
  private int duration;
  private @Nullable String notes;
  private Instant createdAt;
  @Version private Integer version;

  protected LessonHistoryEntry() {}

  /** What happened in the lesson. */
  public record Held(
      LocalDate date,
      String topic,
      @Nullable LocalTime startTime,
      @Nullable LocalTime endTime,
      int duration,
      @Nullable String notes) {}

  public LessonHistoryEntry(
      UUID id,
      UUID ownerId,
      Attendee attendee,
      @Nullable UUID lessonId,
      Held held,
      Instant now) {
    if (held.startTime() != null
        && held.endTime() != null
        && !held.endTime().isAfter(held.startTime())) {
      throw new InvalidScheduleException("The end time has to be after the start time.");
    }
    this.id = id;
    this.ownerId = ownerId;
    this.studentId = attendee.studentId();
    this.groupId = attendee.groupId();
    this.lessonId = lessonId;
    this.date = held.date();
    this.topic = held.topic().strip();
    this.startTime = held.startTime();
    this.endTime = held.endTime();
    this.duration = held.duration();
    this.notes = held.notes();
    this.createdAt = now;
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public @Nullable UUID getStudentId() {
    return studentId;
  }

  public @Nullable UUID getGroupId() {
    return groupId;
  }

  public @Nullable UUID getLessonId() {
    return lessonId;
  }

  public LocalDate getDate() {
    return date;
  }

  public String getTopic() {
    return topic;
  }

  public @Nullable LocalTime getStartTime() {
    return startTime;
  }

  public @Nullable LocalTime getEndTime() {
    return endTime;
  }

  public int getDuration() {
    return duration;
  }

  public @Nullable String getNotes() {
    return notes;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
