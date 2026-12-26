package com.polspeak.content.curriculum.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

/** A subject to teach at one level. */
@Entity
@Table(name = "curriculum_topics")
public class CurriculumTopic {

  @Id private UUID id;
  private UUID ownerId;

  @Enumerated(EnumType.STRING)
  private CefrLevel level;

  @Enumerated(EnumType.STRING)
  private TopicCategory category;

  private String title;
  private String description;
  private int position;

  @ElementCollection(fetch = FetchType.EAGER)
  @Fetch(FetchMode.SUBSELECT)
  @CollectionTable(name = "topic_prerequisites", joinColumns = @JoinColumn(name = "topic_id"))
  @Column(name = "prerequisite_id")
  private Set<UUID> prerequisites = new HashSet<>();

  private Instant createdAt;
  private Instant updatedAt;

  protected CurriculumTopic() {}

  private CurriculumTopic(UUID ownerId, Instant now) {
    this.id = UUID.randomUUID();
    this.ownerId = ownerId;
    this.createdAt = now;
  }

  public static CurriculumTopic create(
      UUID ownerId,
      CefrLevel level,
      TopicCategory category,
      String title,
      String description,
      int position,
      Instant now) {
    var topic = new CurriculumTopic(ownerId, now);
    topic.change(level, category, title, description, position, now);
    return topic;
  }

  public void change(
      CefrLevel newLevel,
      TopicCategory newCategory,
      String newTitle,
      String newDescription,
      int newPosition,
      Instant now) {
    if (newTitle.isBlank()) {
      throw new TopicRuleException("A topic needs a title.");
    }
    if (newTitle.indexOf(0) >= 0 || newDescription.indexOf(0) >= 0) {
      throw new TopicRuleException("The text contains characters that are not allowed.");
    }
    level = newLevel;
    category = newCategory;
    title = newTitle;
    description = newDescription;
    position = newPosition;
    updatedAt = now;
  }

  /** Replaces the topics that come before this one. */
  public void require(Set<UUID> topicIds) {
    if (topicIds.contains(id)) {
      throw new TopicRuleException("A topic cannot be its own prerequisite.");
    }
    prerequisites.retainAll(topicIds);
    prerequisites.addAll(topicIds);
  }

  public Set<UUID> prerequisites() {
    return Set.copyOf(prerequisites);
  }

  public TopicOrder.Entry orderEntry() {
    return new TopicOrder.Entry(id, level, position, prerequisites);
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

  public TopicCategory category() {
    return category;
  }

  public String title() {
    return title;
  }

  public String description() {
    return description;
  }

  public int position() {
    return position;
  }

  public Instant createdAt() {
    return createdAt;
  }

  public Instant updatedAt() {
    return updatedAt;
  }
}
