package com.polspeak.ai.budget.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What one call to a model has cost. */
@Entity
@Table(name = "usage_records")
public class UsageRecord {

  /** The model that was called and what it used. */
  public record Call(
      String provider, String model, long inputTokens, long outputTokens, Duration duration) {}

  @Id private UUID id;
  private UUID ownerId;
  private UUID jobId;
  private String provider;
  private String model;
  private long inputTokens;
  private long outputTokens;
  private long units;
  private long durationMs;

  @Enumerated(EnumType.STRING)
  private UsageResult result;

  private Instant createdAt;

  protected UsageRecord() {}

  public UsageRecord(
      UUID ownerId,
      @Nullable UUID jobId,
      Call call,
      TokenCost cost,
      UsageResult result,
      Instant createdAt) {
    this.id = UUID.randomUUID();
    this.ownerId = ownerId;
    this.jobId = jobId;
    this.provider = call.provider();
    this.model = call.model();
    this.inputTokens = call.inputTokens();
    this.outputTokens = call.outputTokens();
    this.units = cost.of(call.inputTokens(), call.outputTokens());
    this.durationMs = call.duration().toMillis();
    this.result = result;
    this.createdAt = createdAt;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public @Nullable UUID getJobId() {
    return jobId;
  }

  public String getProvider() {
    return provider;
  }

  public String getModel() {
    return model;
  }

  public long getInputTokens() {
    return inputTokens;
  }

  public long getOutputTokens() {
    return outputTokens;
  }

  public long getUnits() {
    return units;
  }

  public long getDurationMs() {
    return durationMs;
  }

  public UsageResult getResult() {
    return result;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
