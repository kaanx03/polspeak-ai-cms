package com.polspeak.notification.message;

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
@Table(name = "messages")
public class Message {

  @Id private UUID id;
  private UUID learnerId;

  @Enumerated(EnumType.STRING)
  private Sender sender;

  private String text;
  private Instant createdAt;
  private @Nullable Instant readAt;
  @Version private Integer version;

  protected Message() {}

  Message(UUID learnerId, Sender sender, String text, Instant createdAt) {
    this.id = UUID.randomUUID();
    this.learnerId = learnerId;
    this.sender = sender;
    this.text = text;
    this.createdAt = createdAt;
  }

  UUID getId() {
    return id;
  }

  UUID getLearnerId() {
    return learnerId;
  }

  Sender getSender() {
    return sender;
  }

  String getText() {
    return text;
  }

  Instant getCreatedAt() {
    return createdAt;
  }

  @Nullable Instant getReadAt() {
    return readAt;
  }
}
