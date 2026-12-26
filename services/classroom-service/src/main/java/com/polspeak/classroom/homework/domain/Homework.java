package com.polspeak.classroom.homework.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

/** A task with a due date that is handed in and graded. */
@Entity
@Table(name = "homework")
public class Homework {

  @Id private UUID id;
  private UUID ownerId;
  private UUID studentId;
  private String title;
  private @Nullable String description;

  @Enumerated(EnumType.STRING)
  @Column(name = "homework_type")
  private HomeworkType type;

  @JdbcTypeCode(SqlTypes.JSON)
  private List<Attachment> teacherFiles;

  @JdbcTypeCode(SqlTypes.JSON)
  private List<Link> teacherLinks;

  private @Nullable UUID lessonContentId;
  private @Nullable LocalDate dueDate;

  @Enumerated(EnumType.STRING)
  private HomeworkStatus status;

  @JdbcTypeCode(SqlTypes.JSON)
  private List<Attachment> studentFiles;

  private @Nullable String studentNote;
  private @Nullable String grade;
  private @Nullable Instant submittedAt;
  private @Nullable Instant reminderSentAt;
  private Instant createdAt;
  @Version private Integer version;

  protected Homework() {}

  public Homework(
      UUID id, UUID ownerId, UUID studentId, String title, HomeworkType type, Instant now) {
    this.id = id;
    this.ownerId = ownerId;
    this.studentId = studentId;
    this.title = title.strip();
    this.type = type;
    this.teacherFiles = new ArrayList<>();
    this.teacherLinks = new ArrayList<>();
    this.studentFiles = new ArrayList<>();
    this.status = HomeworkStatus.PENDING;
    this.createdAt = now;
  }

  /** Replaces an earlier submission. */
  public void submit(List<Attachment> files, @Nullable String note, Instant now) {
    if (status == HomeworkStatus.GRADED) {
      throw new HomeworkStateException("This homework is already graded.");
    }
    if (files.isEmpty() && (note == null || note.isBlank())) {
      throw new EmptySubmissionException();
    }
    studentFiles = new ArrayList<>(files);
    studentNote = note;
    submittedAt = now;
    status = HomeworkStatus.SUBMITTED;
  }

  public void withdraw() {
    if (status != HomeworkStatus.SUBMITTED) {
      throw new HomeworkStateException(
          status == HomeworkStatus.GRADED
              ? "This homework is already graded."
              : "Nothing is handed in.");
    }
    studentFiles = new ArrayList<>();
    studentNote = null;
    submittedAt = null;
    status = HomeworkStatus.PENDING;
  }

  /** Grades a submission, or corrects the grade. */
  public void grade(String newGrade) {
    if (status == HomeworkStatus.PENDING) {
      throw new HomeworkStateException("Nothing is handed in yet.");
    }
    grade = newGrade.strip();
    status = HomeworkStatus.GRADED;
  }

  /** Past the due date and still not handed in. Calculated, never stored. */
  public boolean isLate(LocalDate today) {
    return status == HomeworkStatus.PENDING && dueDate != null && today.isAfter(dueDate);
  }

  public void markReminderSent(Instant now) {
    reminderSentAt = now;
  }

  public void retitle(String value) {
    title = value.strip();
  }

  public void changeDescription(@Nullable String value) {
    description = value;
  }

  public void changeType(HomeworkType value) {
    type = value;
  }

  public void replaceTeacherFiles(List<Attachment> files) {
    teacherFiles = new ArrayList<>(files);
  }

  public void replaceTeacherLinks(List<Link> links) {
    teacherLinks = new ArrayList<>(links);
  }

  public void changeLessonContent(@Nullable UUID value) {
    lessonContentId = value;
  }

  public void changeDueDate(@Nullable LocalDate value) {
    if (!Objects.equals(dueDate, value)) {
      reminderSentAt = null; // the new date gets its own reminder
    }
    dueDate = value;
  }

  public UUID getId() {
    return id;
  }

  public UUID getOwnerId() {
    return ownerId;
  }

  public UUID getStudentId() {
    return studentId;
  }

  public String getTitle() {
    return title;
  }

  public @Nullable String getDescription() {
    return description;
  }

  public HomeworkType getType() {
    return type;
  }

  public List<Attachment> getTeacherFiles() {
    return List.copyOf(teacherFiles);
  }

  public List<Link> getTeacherLinks() {
    return List.copyOf(teacherLinks);
  }

  public @Nullable UUID getLessonContentId() {
    return lessonContentId;
  }

  public @Nullable LocalDate getDueDate() {
    return dueDate;
  }

  public HomeworkStatus getStatus() {
    return status;
  }

  public List<Attachment> getStudentFiles() {
    return List.copyOf(studentFiles);
  }

  public @Nullable String getStudentNote() {
    return studentNote;
  }

  public @Nullable String getGrade() {
    return grade;
  }

  public @Nullable Instant getSubmittedAt() {
    return submittedAt;
  }

  public @Nullable Instant getReminderSentAt() {
    return reminderSentAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
