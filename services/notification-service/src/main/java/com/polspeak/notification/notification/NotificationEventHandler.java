package com.polspeak.notification.notification;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.notification.events.Payload;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/**
 * Turns events into notifications. The recipient is always named in the event, so nothing has to
 * wait for an event of another topic.
 */
@Component
public class NotificationEventHandler implements EventHandler {

  private static final Logger LOG = LoggerFactory.getLogger(NotificationEventHandler.class);

  private final NotificationService notifications;

  NotificationEventHandler(NotificationService notifications) {
    this.notifications = notifications;
  }

  @Override
  public Set<String> types() {
    return Set.of(
        "user.registered",
        "lesson.draft-created",
        "generation.failed",
        "lesson.assigned",
        "lesson.unassigned",
        "homework.assigned",
        "homework.submitted",
        "homework.graded",
        "homework.due-soon",
        "schedule.lesson-created",
        "schedule.lesson-cancelled");
  }

  @Override
  @Transactional
  public void handle(EventEnvelope<JsonNode> event) {
    Payload data = Payload.of(event);
    switch (event.type()) {
      case "user.registered" -> welcome(event, data);
      case "lesson.draft-created" ->
          tellTeacher(
              data,
              null,
              NotificationTexts.draftCreated(
                  data.id("lesson_id"), data.text("title"), data.text("level")));
      case "generation.failed" ->
          tellTeacher(
              data,
              null,
              NotificationTexts.generationFailed(data.text("topic_title"), data.text("reason")));
      case "lesson.assigned" ->
          tellStudent(data, NotificationTexts.lessonAssigned(data.text("lesson_title")));
      case "lesson.unassigned" ->
          tellStudent(data, NotificationTexts.lessonUnassigned(data.text("lesson_title")));
      case "homework.assigned" ->
          tellStudent(
              data,
              NotificationTexts.homeworkAssigned(
                  data.id("homework_id"), data.text("title"), dueDate(data)));
      case "homework.submitted" ->
          tellTeacher(
              data,
              data.id("learner_id"),
              NotificationTexts.homeworkSubmitted(data.text("learner_name"), data.text("title")));
      case "homework.graded" ->
          tellStudent(
              data,
              NotificationTexts.homeworkGraded(
                  data.id("homework_id"), data.text("title"), data.optionalText("grade")));
      case "homework.due-soon" ->
          tellStudent(
              data,
              NotificationTexts.homeworkDueSoon(
                  data.id("homework_id"), data.text("title"), dueDate(data)));
      case "schedule.lesson-created" ->
          tellAttendees(
              data,
              NotificationTexts.lessonScheduled(
                  data.text("title"),
                  LocalDate.parse(data.text("date")),
                  data.text("start_time"),
                  data.text("time_zone"),
                  data.flag("weekly")));
      case "schedule.lesson-cancelled" ->
          tellAttendees(
              data,
              NotificationTexts.lessonCancelled(
                  data.text("title"),
                  LocalDate.parse(data.text("date")),
                  data.text("start_time"),
                  data.text("time_zone"),
                  data.flag("weekly")));
      default -> throw new IllegalStateException("Unexpected event " + event.type());
    }
  }

  private void welcome(EventEnvelope<JsonNode> event, Payload data) {
    UUID userId = data.id("user_id");
    notifications.tell(
        userId, null, event.ownerId(), NotificationTexts.welcome(data.text("role")));
    LOG.info("Received {}: event {}, user {}", event.type(), event.eventId(), userId);
  }

  private void tellTeacher(Payload data, @Nullable UUID learnerId, NotificationContent content) {
    UUID teacher = data.id("owner_id");
    notifications.tell(teacher, learnerId, teacher, content);
  }

  /** A student without a login cannot read a notification. */
  private void tellStudent(Payload data, NotificationContent content) {
    UUID userId = data.optionalId("learner_user_id");
    if (userId != null) {
      notifications.tell(userId, data.id("learner_id"), data.id("owner_id"), content);
    }
  }

  private void tellAttendees(Payload data, NotificationContent content) {
    UUID owner = data.id("owner_id");
    data.ids("learner_user_ids")
        .forEach(userId -> notifications.tell(userId, null, owner, content));
  }

  private static @Nullable LocalDate dueDate(Payload data) {
    String date = data.optionalText("due_date");
    return date == null ? null : LocalDate.parse(date);
  }
}
