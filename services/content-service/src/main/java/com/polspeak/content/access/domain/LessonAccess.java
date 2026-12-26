package com.polspeak.content.access.domain;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A lesson that is assigned to a learner. */
@Entity
@Table(name = "lesson_access")
public class LessonAccess {

  @EmbeddedId private LessonAccessId id;
  private @Nullable UUID userId;

  protected LessonAccess() {}

  public LessonAccess(UUID learnerId, UUID lessonId, @Nullable UUID userId) {
    this.id = new LessonAccessId(learnerId, lessonId);
    this.userId = userId;
  }

  public LessonAccessId id() {
    return id;
  }

  public @Nullable UUID userId() {
    return userId;
  }
}
