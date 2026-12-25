package com.polspeak.classroom.student.domain;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Students who have lessons together. */
@Entity
@Table(name = "student_groups")
public class Group {

  @Id private UUID id;
  private UUID ownerId;
  private String name;

  @Enumerated(EnumType.STRING)
  private CefrLevel level;

  private String color;
  private @Nullable String description;
  private @Nullable String notes;
  @Embedded private @Nullable RecurringSchedule recurringSchedule;
  private Instant createdAt;
  private Instant updatedAt;
  @Version private Integer version;

  protected Group() {}

  public Group(UUID id, UUID ownerId, String name, CefrLevel level, Instant now) {
    this.id = id;
    this.ownerId = ownerId;
    this.name = name.strip();
    this.level = level;
    this.color = Palette.colorFor(id);
    this.createdAt = now;
    this.updatedAt = now;
  }

  public void touch(Instant now) {
    updatedAt = now;
  }

  public void rename(String newName) {
    name = newName.strip();
  }

  public void changeLevel(CefrLevel value) {
    level = value;
  }

  public void changeColor(String value) {
    color = value;
  }

  public void changeDescription(@Nullable String value) {
    description = value;
  }

  public void changeNotes(@Nullable String value) {
    notes = value;
  }

  public void changeRecurringSchedule(@Nullable RecurringSchedule value) {
    recurringSchedule = value;
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public String getName() {
    return name;
  }

  public CefrLevel getLevel() {
    return level;
  }

  public String getColor() {
    return color;
  }

  public @Nullable String getDescription() {
    return description;
  }

  public @Nullable String getNotes() {
    return notes;
  }

  public @Nullable RecurringSchedule getRecurringSchedule() {
    return recurringSchedule;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
