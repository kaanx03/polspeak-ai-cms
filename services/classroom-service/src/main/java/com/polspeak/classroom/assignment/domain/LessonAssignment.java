package com.polspeak.classroom.assignment.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Gives one student access to one lesson of content-service. */
@Entity
@Table(name = "lesson_assignments")
public class LessonAssignment {

  @Id private UUID id;
  private UUID ownerId;
  private UUID studentId;
  private UUID lessonId;
  private String lessonTitle;
  private Instant sharedAt;
  private boolean available;
  @Version private Integer version;

  protected LessonAssignment() {}

  public LessonAssignment(
      UUID id, UUID ownerId, UUID studentId, UUID lessonId, String lessonTitle, Instant now) {
    this.id = id;
    this.ownerId = ownerId;
    this.studentId = studentId;
    this.lessonId = lessonId;
    this.lessonTitle = lessonTitle;
    this.sharedAt = now;
    this.available = true;
  }

  /** The lesson was archived or deleted. */
  public void markUnavailable() {
    available = false;
  }

  /** The lesson is published again and assigned anew. */
  public void renew(String title, Instant now) {
    lessonTitle = title;
    sharedAt = now;
    available = true;
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public UUID getStudentId() {
    return studentId;
  }

  public UUID getLessonId() {
    return lessonId;
  }

  public String getLessonTitle() {
    return lessonTitle;
  }

  public Instant getSharedAt() {
    return sharedAt;
  }

  public boolean isAvailable() {
    return available;
  }
}
