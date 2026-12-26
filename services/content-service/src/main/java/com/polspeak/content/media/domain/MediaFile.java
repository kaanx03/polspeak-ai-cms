package com.polspeak.content.media.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * An uploaded file; its content is in the {@link FileStore}. A file with a learner is an attachment
 * between the teacher and this student. All others are in the library of the teacher.
 */
@Entity
@Table(name = "media_files")
public class MediaFile {

  /** Files are read at this path followed by their id. */
  public static final String ADDRESS = "/api/v1/media/files/";

  private static final int LONGEST_NAME = 255;

  @Id private UUID id;
  private UUID ownerId;
  private @Nullable UUID learnerId;
  private @Nullable UUID folderId;
  private String name;
  private String mediaType;

  @Enumerated(EnumType.STRING)
  private FileKind kind;

  private long size;
  private boolean pinned;
  private Instant createdAt;

  protected MediaFile() {}

  public MediaFile(
      UUID id,
      UUID ownerId,
      @Nullable UUID learnerId,
      String name,
      FileFormat format,
      long size,
      Instant now) {
    this.id = id;
    this.ownerId = ownerId;
    this.learnerId = learnerId;
    this.mediaType = format.mediaType();
    this.kind = format.kind();
    this.size = size;
    this.createdAt = now;
    rename(name);
  }

  /** Keeps the last part of a path, without control characters. */
  public final void rename(String newName) {
    String last =
        newName.substring(Math.max(newName.lastIndexOf('/'), newName.lastIndexOf('\\')) + 1);
    String clean = last.replaceAll("\\p{Cntrl}", "").strip();
    name = clean.isEmpty() ? "file" : clean.substring(0, Math.min(clean.length(), LONGEST_NAME));
  }

  public void moveTo(@Nullable UUID newFolderId) {
    folderId = newFolderId;
  }

  public void pin(boolean isPinned) {
    pinned = isPinned;
  }

  public UUID id() {
    return id;
  }

  public UUID ownerId() {
    return ownerId;
  }

  public @Nullable UUID learnerId() {
    return learnerId;
  }

  public @Nullable UUID folderId() {
    return folderId;
  }

  public String name() {
    return name;
  }

  public String mediaType() {
    return mediaType;
  }

  public FileKind kind() {
    return kind;
  }

  public long size() {
    return size;
  }

  public boolean pinned() {
    return pinned;
  }

  public Instant createdAt() {
    return createdAt;
  }

  /** The address that lessons, homework and messages store. */
  public String address() {
    return ADDRESS + id;
  }
}
