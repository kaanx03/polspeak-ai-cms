package com.polspeak.user.account;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "users")
public class User {

  @Id private UUID id;
  private String email;
  private String passwordHash;
  private String displayName;

  @Enumerated(EnumType.STRING)
  private UserRole role;

  @Enumerated(EnumType.STRING)
  private UserStatus status;

  private int sessionVersion;
  private @Nullable UUID learnerId;
  private Instant createdAt;
  @Version private Integer version;

  protected User() {}

  public User(
      UUID id,
      String email,
      String passwordHash,
      String displayName,
      UserRole role,
      UserStatus status,
      Instant createdAt) {
    this.id = id;
    this.email = email;
    this.passwordHash = passwordHash;
    this.displayName = displayName;
    this.role = role;
    this.status = status;
    this.createdAt = createdAt;
  }

  /** Connects this login with the student profile it was created for. */
  public void linkLearner(UUID learner) {
    learnerId = learner;
  }

  public void rename(String newName) {
    displayName = newName;
  }

  public void changeRole(UserRole newRole) {
    role = newRole;
  }

  public void changeStatus(UserStatus newStatus) {
    status = newStatus;
  }

  public void changePasswordHash(String newHash) {
    passwordHash = newHash;
  }

  /** Makes every token issued so far invalid. */
  public void endAllSessions() {
    sessionVersion++;
  }

  public boolean isActiveAdmin() {
    return role == UserRole.ADMIN && status == UserStatus.ACTIVE;
  }

  public UUID getId() {
    return id;
  }

  /** The student profile in classroom-service, if this login belongs to one. */
  public @Nullable UUID getLearnerId() {
    return learnerId;
  }

  public String getEmail() {
    return email;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public String getDisplayName() {
    return displayName;
  }

  public UserRole getRole() {
    return role;
  }

  public UserStatus getStatus() {
    return status;
  }

  public int getSessionVersion() {
    return sessionVersion;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
