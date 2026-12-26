package com.polspeak.content.media.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A folder in the library of a teacher. */
@Entity
@Table(name = "media_folders")
public class Folder {

  @Id private UUID id;
  private UUID ownerId;
  private String name;
  private String color;
  private Instant createdAt;

  protected Folder() {}

  public Folder(UUID ownerId, String name, String color, Instant now) {
    this.id = UUID.randomUUID();
    this.ownerId = ownerId;
    this.createdAt = now;
    change(name, color);
  }

  public final void change(String newName, String newColor) {
    name = newName.strip();
    color = newColor;
  }

  public UUID id() {
    return id;
  }

  public UUID ownerId() {
    return ownerId;
  }

  public String name() {
    return name;
  }

  public String color() {
    return color;
  }

  public Instant createdAt() {
    return createdAt;
  }
}
