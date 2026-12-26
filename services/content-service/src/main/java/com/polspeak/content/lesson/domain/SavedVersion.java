package com.polspeak.content.lesson.domain;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.module.LessonModule;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

/** The content of a lesson as it was saved once. It never changes. */
@Entity
@Table(name = "lesson_versions")
public class SavedVersion {

  @Id private UUID id;
  private UUID lessonId;
  private int number;
  private boolean aiDraft;

  @Enumerated(EnumType.STRING)
  private CefrLevel level;

  private String title;
  private String description;
  private @Nullable UUID topicId;

  @JdbcTypeCode(SqlTypes.JSON)
  private List<LessonModule> modules;

  private Instant createdAt;

  protected SavedVersion() {}

  private SavedVersion(Lesson lesson, int number, boolean aiDraft) {
    this.id = UUID.randomUUID();
    this.lessonId = lesson.id();
    this.number = number;
    this.aiDraft = aiDraft;
    this.level = lesson.level();
    this.title = lesson.title();
    this.description = lesson.description();
    this.topicId = lesson.topicId();
    this.modules = new ArrayList<>(lesson.modules());
    this.createdAt = lesson.updatedAt();
  }

  /** The first state of a new lesson. */
  public static SavedVersion first(Lesson lesson) {
    return new SavedVersion(lesson, 1, lesson.origin() == LessonOrigin.AI);
  }

  /** The state of a lesson after a change. */
  public static SavedVersion next(Lesson lesson, int number) {
    return new SavedVersion(lesson, number, false);
  }

  public LessonContent content() {
    return new LessonContent(level, title, description, topicId, modules);
  }

  public UUID lessonId() {
    return lessonId;
  }

  public int number() {
    return number;
  }

  public boolean isAiDraft() {
    return aiDraft;
  }

  public Instant createdAt() {
    return createdAt;
  }
}
