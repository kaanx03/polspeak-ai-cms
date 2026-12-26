package com.polspeak.ai.generation.domain;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/** One request to the model and how far it has come. */
@Entity
@Table(name = "generation_jobs")
public class GenerationJob {

  public static final int MAX_ATTEMPTS = 3;

  private static final int REASON_LENGTH = 1000;
  private static final int TITLE_LENGTH = 200;
  private static final Pattern COMMA = Pattern.compile(",");

  @Id private UUID id;
  private UUID ownerId;

  @Enumerated(EnumType.STRING)
  private CefrLevel level;

  private UUID topicId;
  private String topicTitle;

  @Enumerated(EnumType.STRING)
  private LessonLength length;

  private String moduleTypes;
  private String note;

  @Enumerated(EnumType.STRING)
  private GenerationStatus status;

  @Enumerated(EnumType.STRING)
  private GenerationStep step;

  private String failureReason;
  private UUID lessonId;
  private int attempts;
  private Instant createdAt;
  private Instant updatedAt;
  private Instant deferredSince;
  private Instant nextTryAt;
  private int deferrals;
  @Version private Integer version;

  protected GenerationJob() {}

  public GenerationJob(UUID id, UUID ownerId, GenerationSettings settings, Instant now) {
    this.id = id;
    this.ownerId = ownerId;
    this.level = settings.level();
    this.topicId = settings.topicId();
    this.length = settings.length();
    this.moduleTypes =
        settings.moduleTypes().stream().map(ModuleType::name).collect(Collectors.joining(","));
    this.note = settings.note();
    this.status = GenerationStatus.REQUESTED;
    this.step = GenerationStep.WAITING;
    this.createdAt = now;
    this.updatedAt = now;
  }

  /** Whether a worker may take the job: it waits, or the worker that had it has stopped. */
  public boolean canBeTaken(Instant now, Duration staleAfter) {
    return status == GenerationStatus.REQUESTED
        || status == GenerationStatus.DEFERRED
        || (status == GenerationStatus.RUNNING && updatedAt.isBefore(now.minus(staleAfter)));
  }

  public void take(Instant now) {
    status = GenerationStatus.RUNNING;
    nextTryAt = null;
    progress(GenerationStep.COLLECTING_CONTEXT, now);
  }

  public void progress(GenerationStep newStep, Instant now) {
    step = newStep;
    updatedAt = now;
  }

  public void topicFound(String title) {
    topicTitle = shorten(title, TITLE_LENGTH);
  }

  public boolean hasAttemptsLeft() {
    return attempts < MAX_ATTEMPTS;
  }

  /** Counts an answer of the model, good or not. */
  public void attemptMade() {
    attempts++;
  }

  public void complete(Instant now) {
    status = GenerationStatus.COMPLETED;
    progress(GenerationStep.FINISHED, now);
  }

  public void fail(String reason, Instant now) {
    status = GenerationStatus.FAILED;
    failureReason = shorten(reason, REASON_LENGTH);
    nextTryAt = null;
    progress(GenerationStep.FINISHED, now);
  }

  /** Puts the job aside to try again later, unless it has waited too long already. */
  public boolean defer(RetryPolicy policy, Instant now) {
    if (deferredSince == null) {
      deferredSince = now;
    }
    Instant giveUpAt = deferredSince.plus(policy.failAfter());
    if (!now.isBefore(giveUpAt)) {
      return false;
    }
    Instant next = now.plus(policy.pause(deferrals++));
    nextTryAt = next.isBefore(giveUpAt) ? next : giveUpAt;
    status = GenerationStatus.DEFERRED;
    progress(GenerationStep.WAITING, now);
    return true;
  }

  /** content-service has saved the lesson. */
  public void draftSaved(UUID savedLessonId) {
    lessonId = savedLessonId;
  }

  public GenerationSettings settings() {
    List<ModuleType> types = COMMA.splitAsStream(moduleTypes).map(ModuleType::valueOf).toList();
    return new GenerationSettings(level, topicId, length, types, note);
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public @Nullable String getTopicTitle() {
    return topicTitle;
  }

  public GenerationStatus getStatus() {
    return status;
  }

  public GenerationStep getStep() {
    return step;
  }

  public @Nullable String getFailureReason() {
    return failureReason;
  }

  public @Nullable UUID getLessonId() {
    return lessonId;
  }

  public int getAttempts() {
    return attempts;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public @Nullable Instant getNextTryAt() {
    return nextTryAt;
  }

  private static String shorten(String text, int length) {
    return text.length() <= length ? text : text.substring(0, length);
  }
}
