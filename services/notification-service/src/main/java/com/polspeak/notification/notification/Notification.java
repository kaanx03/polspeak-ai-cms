package com.polspeak.notification.notification;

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
@Table(name = "notifications")
public class Notification {

  @Id private UUID id;
  private UUID userId;
  private @Nullable UUID learnerId;

  @Enumerated(EnumType.STRING)
  private NotificationType type;

  private String title;
  private String text;
  private String link;
  private Instant createdAt;
  private @Nullable Instant readAt;
  @Version private Integer version;

  protected Notification() {}

  Notification(
      UUID userId, @Nullable UUID learnerId, NotificationContent content, Instant createdAt) {
    this.id = UUID.randomUUID();
    this.userId = userId;
    this.learnerId = learnerId;
    this.type = content.type();
    this.title = content.title();
    this.text = content.text();
    this.link = content.link();
    this.createdAt = createdAt;
  }

  /** Keeps the first time, so repeating changes nothing. */
  void markRead(Instant now) {
    if (readAt == null) {
      readAt = now;
    }
  }

  UUID getId() {
    return id;
  }

  UUID getUserId() {
    return userId;
  }

  @Nullable UUID getLearnerId() {
    return learnerId;
  }

  NotificationType getType() {
    return type;
  }

  String getTitle() {
    return title;
  }

  String getText() {
    return text;
  }

  String getLink() {
    return link;
  }

  Instant getCreatedAt() {
    return createdAt;
  }

  boolean isRead() {
    return readAt != null;
  }
}
