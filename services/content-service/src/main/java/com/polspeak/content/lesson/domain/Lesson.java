package com.polspeak.content.lesson.domain;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.module.LessonModule;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

/** Teaching material made of modules. A published lesson is always complete. */
@Entity
@Table(name = "lessons")
@DynamicUpdate // a change of the content must not undo a reordering made at the same time
public class Lesson {

  @Id private UUID id;
  private UUID ownerId;

  @Enumerated(EnumType.STRING)
  private CefrLevel level;

  private String title;
  private String description;
  private @Nullable UUID topicId;

  @Enumerated(EnumType.STRING)
  private LessonStatus status;

  @Enumerated(EnumType.STRING)
  private LessonOrigin origin;

  private int position;
  private @Nullable UUID sourceJobId;

  @JdbcTypeCode(SqlTypes.JSON)
  private List<LessonModule> modules;

  @Version private Integer version;
  private Instant createdAt;
  private Instant updatedAt;

  protected Lesson() {}

  private Lesson(
      UUID ownerId,
      LessonContent content,
      LessonOrigin origin,
      @Nullable UUID sourceJobId,
      int position,
      Instant now) {
    this.id = UUID.randomUUID();
    this.ownerId = ownerId;
    this.status = LessonStatus.DRAFT;
    this.origin = origin;
    this.sourceJobId = sourceJobId;
    this.position = position;
    this.createdAt = now;
    apply(content, now);
  }

  /** A new draft written by the teacher. */
  public static Lesson draft(UUID ownerId, LessonContent content, int position, Instant now) {
    return new Lesson(ownerId, content, LessonOrigin.MANUAL, null, position, now);
  }

  /** A new draft written by the AI for one generation job. */
  public static Lesson aiDraft(
      UUID ownerId, LessonContent content, UUID jobId, int position, Instant now) {
    return new Lesson(ownerId, content, LessonOrigin.AI, jobId, position, now);
  }

  /** Replaces the content. Nothing changes if the new content is refused. */
  public void change(LessonContent content, Instant now) {
    if (status == LessonStatus.ARCHIVED) {
      throw new LessonStateException("An archived lesson cannot be changed.");
    }
    apply(content, now);
  }

  public void publish(Instant now) {
    if (status != LessonStatus.DRAFT) {
      throw new LessonStateException("Only a draft can be published.");
    }
    LessonRules.require(title, description, modules, true);
    status = LessonStatus.PUBLISHED;
    updatedAt = now;
  }

  public void unpublish(Instant now) {
    if (status != LessonStatus.PUBLISHED) {
      throw new LessonStateException("Only a published lesson can return to draft.");
    }
    status = LessonStatus.DRAFT;
    updatedAt = now;
  }

  public void archive(Instant now) {
    if (status == LessonStatus.ARCHIVED) {
      throw new LessonStateException("The lesson is already archived.");
    }
    status = LessonStatus.ARCHIVED;
    updatedAt = now;
  }

  /** Brings an archived lesson back as a draft, so that it is checked before students see it. */
  public void restore(Instant now) {
    if (status != LessonStatus.ARCHIVED) {
      throw new LessonStateException("Only an archived lesson can be restored.");
    }
    status = LessonStatus.DRAFT;
    updatedAt = now;
  }

  /** Refuses a request that is based on an older state of the lesson. */
  public void requireVersion(int expected) {
    if (version() != expected) {
      throw new LessonStateException("This lesson was changed elsewhere. Reload it and try again.");
    }
  }

  private void apply(LessonContent content, Instant now) {
    LessonRules.require(
        content.title(),
        content.description(),
        content.modules(),
        status == LessonStatus.PUBLISHED);
    level = content.level();
    title = content.title();
    description = content.description();
    topicId = content.topicId();
    modules = new ArrayList<>(content.modules());
    updatedAt = now;
  }

  public LessonContent content() {
    return new LessonContent(level, title, description, topicId, modules);
  }

  public UUID id() {
    return id;
  }

  public UUID ownerId() {
    return ownerId;
  }

  public CefrLevel level() {
    return level;
  }

  public String title() {
    return title;
  }

  public String description() {
    return description;
  }

  public @Nullable UUID topicId() {
    return topicId;
  }

  public LessonStatus status() {
    return status;
  }

  public LessonOrigin origin() {
    return origin;
  }

  public @Nullable UUID sourceJobId() {
    return sourceJobId;
  }

  public int position() {
    return position;
  }

  public List<LessonModule> modules() {
    return List.copyOf(modules);
  }

  public int version() {
    return version == null ? 0 : version;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public Instant updatedAt() {
    return updatedAt;
  }
}
