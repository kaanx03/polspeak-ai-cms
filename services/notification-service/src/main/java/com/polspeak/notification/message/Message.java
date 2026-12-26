package com.polspeak.notification.message;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "messages")
public class Message {

  @Id private UUID id;
  private UUID learnerId;

  @Enumerated(EnumType.STRING)
  private Sender sender;

  private String text;

  @JdbcTypeCode(SqlTypes.JSON)
  private @Nullable List<MessageFile> files;

  private Instant createdAt;
  private @Nullable Instant readAt;
  @Version private Integer version;

  protected Message() {}

  Message(UUID learnerId, Sender sender, String text, List<MessageFile> files, Instant createdAt) {
    this.id = UUID.randomUUID();
    this.learnerId = learnerId;
    this.sender = sender;
    this.text = text;
    this.files = files.isEmpty() ? null : List.copyOf(files);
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

  List<MessageFile> getFiles() {
    return files == null ? List.of() : files;
  }

  Instant getCreatedAt() {
    return createdAt;
  }

  @Nullable Instant getReadAt() {
    return readAt;
  }
}
