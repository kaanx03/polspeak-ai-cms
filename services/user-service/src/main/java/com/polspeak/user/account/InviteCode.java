package com.polspeak.user.account;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** Activates one registration. The version column stops two registrations from sharing it. */
@Entity
@Table(name = "invite_codes")
public class InviteCode {

  @Id private String code;
  private Instant expiresAt;
  private UUID usedBy;
  private Instant usedAt;
  @Version private Integer version;

  protected InviteCode() {}

  public InviteCode(String code, Instant expiresAt) {
    this.code = code;
    this.expiresAt = expiresAt;
  }

  public boolean isUsable(Instant now) {
    return usedAt == null && now.isBefore(expiresAt);
  }

  public void use(UUID user, Instant now) {
    usedBy = user;
    usedAt = now;
  }

  public String getCode() {
    return code;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public UUID getUsedBy() {
    return usedBy;
  }
}
