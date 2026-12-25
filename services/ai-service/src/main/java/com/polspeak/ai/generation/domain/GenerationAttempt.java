package com.polspeak.ai.generation.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** One answer of the model and what the checks said about it. */
@Entity
@Table(name = "generation_attempts")
public class GenerationAttempt {

  @Id private UUID id;
  private UUID jobId;
  private int number;
  private String failedCheck;
  private String reason;
  private Instant createdAt;

  protected GenerationAttempt() {}

  /**
   * Records an attempt.
   *
   * @param failedCheck the check that rejected it, or nothing if it passed or gave no lesson
   * @param reason why it was rejected, or nothing if it passed
   */
  public GenerationAttempt(
      UUID jobId,
      int number,
      @Nullable String failedCheck,
      @Nullable String reason,
      Instant createdAt) {
    this.id = UUID.randomUUID();
    this.jobId = jobId;
    this.number = number;
    this.failedCheck = failedCheck;
    this.reason = reason;
    this.createdAt = createdAt;
  }

  public UUID getJobId() {
    return jobId;
  }

  public int getNumber() {
    return number;
  }

  public @Nullable String getFailedCheck() {
    return failedCheck;
  }

  public @Nullable String getReason() {
    return reason;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
