package com.polspeak.classroom.student.domain;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

/** A learner's profile, which may or may not have a login. */
@Entity
@Table(name = "students")
public class Student {

  private static final Pattern SPACES = Pattern.compile("\\s+");

  @Id private UUID id;
  private UUID ownerId;
  private String name;
  private String initials;
  private String color;

  @Enumerated(EnumType.STRING)
  private CefrLevel level;

  @Enumerated(EnumType.STRING)
  private StudentStatus status;

  private @Nullable UUID groupId;
  private @Nullable String email;
  private @Nullable String phone;
  private @Nullable String parentName;
  private @Nullable String parentEmail;
  private @Nullable String parentPhone;
  private @Nullable String notes;
  @Embedded private @Nullable RecurringSchedule recurringSchedule;

  @JdbcTypeCode(SqlTypes.JSON)
  private List<UUID> topicsCovered;

  @JdbcTypeCode(SqlTypes.JSON)
  private List<String> customTopics;

  private @Nullable UUID userId;
  private Instant createdAt;
  private Instant updatedAt;
  @Version private Integer version;

  protected Student() {}

  public Student(UUID id, UUID ownerId, String name, CefrLevel level, Instant now) {
    this.id = id;
    this.ownerId = ownerId;
    this.name = name.strip();
    this.initials = initialsOf(name);
    this.color = Palette.colorFor(id);
    this.level = level;
    this.status = StudentStatus.ACTIVE;
    this.topicsCovered = new ArrayList<>();
    this.customTopics = new ArrayList<>();
    this.createdAt = now;
    this.updatedAt = now;
  }

  /** The first letters of the first two words of a name. */
  static String initialsOf(String name) {
    String letters =
        SPACES
            .splitAsStream(name.strip())
            .limit(2)
            .map(word -> Character.toString(word.codePointAt(0)))
            .collect(Collectors.joining())
            .toUpperCase(Locale.ROOT);
    return letters.length() > 4 ? letters.substring(0, 4) : letters;
  }

  /** Links the login; a student has at most one. */
  public void linkLogin(UUID login, Instant now) {
    if (userId != null) {
      throw new LoginExistsException();
    }
    userId = login;
    updatedAt = now;
  }

  public void touch(Instant now) {
    updatedAt = now;
  }

  public void rename(String newName) {
    name = newName.strip();
  }

  public void changeInitials(String value) {
    initials = value;
  }

  public void changeColor(String value) {
    color = value;
  }

  public void changeLevel(CefrLevel value) {
    level = value;
  }

  public void changeStatus(StudentStatus value) {
    status = value;
  }

  public void moveToGroup(@Nullable UUID group) {
    groupId = group;
  }

  public void changeEmail(@Nullable String value) {
    email = value;
  }

  public void changePhone(@Nullable String value) {
    phone = value;
  }

  public void changeParentName(@Nullable String value) {
    parentName = value;
  }

  public void changeParentEmail(@Nullable String value) {
    parentEmail = value;
  }

  public void changeParentPhone(@Nullable String value) {
    parentPhone = value;
  }

  public void changeNotes(@Nullable String value) {
    notes = value;
  }

  public void changeRecurringSchedule(@Nullable RecurringSchedule value) {
    recurringSchedule = value;
  }

  public void replaceTopicsCovered(List<UUID> topics) {
    topicsCovered = new ArrayList<>(topics);
  }

  public void replaceCustomTopics(List<String> topics) {
    customTopics = new ArrayList<>(topics);
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public String getName() {
    return name;
  }

  public String getInitials() {
    return initials;
  }

  public String getColor() {
    return color;
  }

  public CefrLevel getLevel() {
    return level;
  }

  public StudentStatus getStatus() {
    return status;
  }

  public @Nullable UUID getGroupId() {
    return groupId;
  }

  public @Nullable String getEmail() {
    return email;
  }

  public @Nullable String getPhone() {
    return phone;
  }

  public @Nullable String getParentName() {
    return parentName;
  }

  public @Nullable String getParentEmail() {
    return parentEmail;
  }

  public @Nullable String getParentPhone() {
    return parentPhone;
  }

  public @Nullable String getNotes() {
    return notes;
  }

  public @Nullable RecurringSchedule getRecurringSchedule() {
    return recurringSchedule;
  }

  public List<UUID> getTopicsCovered() {
    return List.copyOf(topicsCovered);
  }

  public List<String> getCustomTopics() {
    return List.copyOf(customTopics);
  }

  public @Nullable UUID getUserId() {
    return userId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
