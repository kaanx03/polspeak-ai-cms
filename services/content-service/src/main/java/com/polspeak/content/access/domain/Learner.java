package com.polspeak.content.access.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A student of a teacher, and the account they sign in with, if they have one. */
@Entity
@Table(name = "learner")
public class Learner {

  @Id private UUID learnerId;
  private UUID ownerId;
  private @Nullable UUID userId;

  protected Learner() {}

  public Learner(UUID learnerId, UUID ownerId, @Nullable UUID userId) {
    this.learnerId = learnerId;
    this.ownerId = ownerId;
    this.userId = userId;
  }

  public UUID id() {
    return learnerId;
  }

  public UUID ownerId() {
    return ownerId;
  }

  public @Nullable UUID userId() {
    return userId;
  }
}
