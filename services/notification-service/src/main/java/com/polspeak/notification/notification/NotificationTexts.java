package com.polspeak.notification.notification;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** All the sentences of the notifications. */
final class NotificationTexts {

  private static final DateTimeFormatter DAY =
      DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);
  private static final int NAME_LENGTH = 150;
  private static final int REASON_LENGTH = 500;

  private NotificationTexts() {}

  static NotificationContent welcome(String role) {
    String link =
        switch (role) {
          case "STUDENT" -> "/student";
          default -> "/dashboard";
        };
    return new NotificationContent(
        NotificationType.USER_REGISTERED,
        "Welcome to PolSpeak",
        "Your account has been created.",
        link);
  }

  static NotificationContent draftCreated(UUID lessonId, String title, String level) {
    return new NotificationContent(
        NotificationType.LESSON_DRAFT_CREATED,
        "Your draft is ready",
        "Your draft \"" + shorten(title, NAME_LENGTH) + "\" is ready to review.",
        "/lessons/" + level + "/" + lessonId + "/edit");
  }

  static NotificationContent generationFailed(String topic, String reason) {
    return new NotificationContent(
        NotificationType.GENERATION_FAILED,
        "The draft could not be generated",
        "No draft was made for \""
            + shorten(topic, NAME_LENGTH)
            + "\". "
            + shorten(reason, REASON_LENGTH),
        "/lessons");
  }

  static NotificationContent lessonAssigned(String title) {
    return new NotificationContent(
        NotificationType.LESSON_ASSIGNED,
        "New lesson",
        "The lesson \"" + shorten(title, NAME_LENGTH) + "\" was assigned to you.",
        "/student");
  }

  static NotificationContent lessonUnassigned(String title) {
    return new NotificationContent(
        NotificationType.LESSON_UNASSIGNED,
        "Lesson removed",
        "The lesson \"" + shorten(title, NAME_LENGTH) + "\" is no longer assigned to you.",
        "/student");
  }

  static NotificationContent homeworkAssigned(
      UUID homeworkId, String title, @Nullable LocalDate due) {
    String when = due == null ? "" : " It is due on " + DAY.format(due) + ".";
    return new NotificationContent(
        NotificationType.HOMEWORK_ASSIGNED,
        "New homework",
        "You have new homework: \"" + shorten(title, NAME_LENGTH) + "\"." + when,
        homeworkOfStudent(homeworkId));
  }

  static NotificationContent homeworkSubmitted(String student, String title) {
    return new NotificationContent(
        NotificationType.HOMEWORK_SUBMITTED,
        "Homework submitted",
        shorten(student, NAME_LENGTH)
            + " handed in \""
            + shorten(title, NAME_LENGTH)
            + "\".",
        "/teacher/homework");
  }

  static NotificationContent homeworkGraded(
      UUID homeworkId, String title, @Nullable String grade) {
    String result = grade == null ? "" : " Grade: " + shorten(grade, NAME_LENGTH) + ".";
    return new NotificationContent(
        NotificationType.HOMEWORK_GRADED,
        "Homework graded",
        "Your homework \"" + shorten(title, NAME_LENGTH) + "\" was graded." + result,
        homeworkOfStudent(homeworkId));
  }

  static NotificationContent homeworkDueSoon(
      UUID homeworkId, String title, @Nullable LocalDate due) {
    String when = due == null ? "soon" : "on " + DAY.format(due);
    return new NotificationContent(
        NotificationType.HOMEWORK_DUE_SOON,
        "Homework due soon",
        "Your homework \"" + shorten(title, NAME_LENGTH) + "\" is due " + when + ".",
        homeworkOfStudent(homeworkId));
  }

  static NotificationContent lessonScheduled(
      String title, LocalDate date, String time, String zone, boolean weekly) {
    String when = (weekly ? "every week from " : "on ") + DAY.format(date);
    return new NotificationContent(
        NotificationType.SCHEDULE_LESSON_CREATED,
        "Lesson scheduled",
        "\""
            + shorten(title, NAME_LENGTH)
            + "\" is scheduled "
            + when
            + " at "
            + time
            + " ("
            + zone
            + ").",
        "/student");
  }

  static NotificationContent lessonCancelled(
      String title, LocalDate date, String time, String zone, boolean weekly) {
    String when = (weekly ? "every week from " : "on ") + DAY.format(date);
    return new NotificationContent(
        NotificationType.SCHEDULE_LESSON_CANCELLED,
        "Lesson cancelled",
        "\""
            + shorten(title, NAME_LENGTH)
            + "\", planned "
            + when
            + " at "
            + time
            + " ("
            + zone
            + "), was cancelled.",
        "/student");
  }

  private static String homeworkOfStudent(UUID homeworkId) {
    return "/student/homework/" + homeworkId;
  }

  private static String shorten(String value, int length) {
    if (value.length() <= length) {
      return value;
    }
    int end = Character.isHighSurrogate(value.charAt(length - 2)) ? length - 2 : length - 1;
    return value.substring(0, end) + "…";
  }
}
