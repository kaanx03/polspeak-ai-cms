package com.polspeak.notification.directory;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A student, their teacher and their login. */
@Entity
@Table(name = "people")
public class Person {

  @Id private UUID learnerId;
  private @Nullable UUID userId;
  private UUID ownerId;
  private String displayName;

  protected Person() {}

  Person(UUID learnerId, @Nullable UUID userId, UUID ownerId, String displayName) {
    this.learnerId = learnerId;
    this.userId = userId;
    this.ownerId = ownerId;
    this.displayName = displayName;
  }

  public UUID getLearnerId() {
    return learnerId;
  }

  public @Nullable UUID getUserId() {
    return userId;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public String getDisplayName() {
    return displayName;
  }
}
