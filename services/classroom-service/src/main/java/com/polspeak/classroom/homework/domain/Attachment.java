package com.polspeak.classroom.homework.domain;

import java.util.Optional;
import java.util.UUID;

/** A file by its name and address. */
public record Attachment(String name, String url) {

  private static final String UPLOADED = "/api/v1/media/files/";

  /** The id in content-service, or nothing for a file from elsewhere. */
  public Optional<UUID> uploadedId() {
    if (!url.startsWith(UPLOADED)) {
      return Optional.empty();
    }
    try {
      return Optional.of(UUID.fromString(url.substring(UPLOADED.length())));
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }
}
