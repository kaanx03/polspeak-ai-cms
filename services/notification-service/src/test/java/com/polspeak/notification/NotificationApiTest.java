package com.polspeak.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

public class NotificationApiTest extends ApiTest {

  private static final String PATH = "/api/v1/notifications";

  @Test
  void reportsHealthy() {
    assertThat(get("/actuator/health", null)).hasStatus(200);
  }

  @Test
  void aRequestWithoutATokenIsRefused() {
    assertThat(get(PATH, null)).hasStatus(401);
  }

  @Test
  void aNewUserIsWelcomed() {
    Caller teacher = Caller.teacher();

    register(teacher);

    JsonNode page = read(get(PATH, teacher));
    assertThat(page.get("total").asLong()).isEqualTo(1);
    assertThat(page.get("unread_count").asLong()).isEqualTo(1);
    assertThat(page.get("items").get(0).get("type").asString()).isEqualTo("USER_REGISTERED");
    assertThat(page.get("items").get(0).get("read").asBoolean()).isFalse();
    assertThat(events.pushes(teacher.id())).isEqualTo(1);
  }

  @Test
  void aUserSeesAndMarksOnlyTheirOwnNotifications() {
    Caller teacher = Caller.teacher();
    Caller other = Caller.teacher();
    register(teacher);
    String id = read(get(PATH, teacher)).get("items").get(0).get("id").asString();

    assertThat(read(get(PATH, other)).get("total").asLong()).isZero();
    assertThat(post(PATH + "/" + id + "/read", other, null)).hasStatus(404);
    assertThat(post(PATH + "/" + id + "/read", teacher, null)).hasStatus(200);
    assertThat(post(PATH + "/" + id + "/read", teacher, null)).hasStatus(200);
    assertThat(read(get(PATH, teacher)).get("unread_count").asLong()).isZero();
  }

  @Test
  void allNotificationsCanBeMarkedAtOnce() {
    Caller admin = Caller.admin();
    register(admin);
    register(admin);

    assertThat(send(HttpMethod.POST, PATH + "/read-all", admin, null)).hasStatus(204);

    assertThat(read(get(PATH, admin)).get("unread_count").asLong()).isZero();
  }

  @Test
  void anInvalidPageSizeIsRefused() {
    assertThat(get(PATH + "?size=101", Caller.teacher())).hasStatus(400);
  }

  @Test
  void homeworkIsToldToTheStudentAndASubmissionToTheTeacher() {
    Caller teacher = Caller.teacher();
    Caller student = Caller.student();
    UUID learnerId = addStudent(teacher, student);

    happened("homework.assigned", teacher.id(), homework(teacher, learnerId, student.id()));
    happened("homework.submitted", teacher.id(), homework(teacher, learnerId, student.id()));

    assertThat(types(student)).containsExactly("HOMEWORK_ASSIGNED");
    assertThat(types(teacher)).containsExactly("HOMEWORK_SUBMITTED");
  }

  @Test
  void aStudentWithoutALoginGetsNoNotification() {
    Caller teacher = Caller.teacher();
    UUID learnerId = addStudent(teacher, null);

    happened("homework.assigned", teacher.id(), homework(teacher, learnerId, null));

    assertThat(events.pushes(teacher.id())).isZero();
    assertThat(types(teacher)).isEmpty();
  }

  @Test
  void everyAttendeeHearsAboutAScheduledLesson() {
    Caller teacher = Caller.teacher();
    Caller first = Caller.student();
    Caller second = Caller.student();

    happened(
        "schedule.lesson-created",
        teacher.id(),
        Map.of(
            "scheduled_lesson_id",
            UUID.randomUUID(),
            "owner_id",
            teacher.id(),
            "learner_user_ids",
            List.of(first.id(), second.id()),
            "title",
            "Conversation",
            "date",
            "2027-01-04",
            "start_time",
            "17:00",
            "time_zone",
            "Europe/Warsaw",
            "weekly",
            true));

    assertThat(types(first)).containsExactly("SCHEDULE_LESSON_CREATED");
    assertThat(types(second)).containsExactly("SCHEDULE_LESSON_CREATED");
  }

  @Test
  void deletingAStudentRemovesWhatWasToldToAndAboutThem() {
    Caller teacher = Caller.teacher();
    Caller student = Caller.student();
    UUID learnerId = addStudent(teacher, student);
    happened("homework.assigned", teacher.id(), homework(teacher, learnerId, student.id()));
    happened("homework.submitted", teacher.id(), homework(teacher, learnerId, student.id()));

    deleteStudent(teacher, learnerId, student);

    assertThat(types(student)).isEmpty();
    assertThat(types(teacher)).isEmpty();
  }

  private void register(Caller user) {
    happened(
        "user.registered",
        null,
        Map.of("user_id", user.id(), "display_name", "Invented", "role", user.role()));
  }

  private List<String> types(Caller user) {
    return read(get(PATH, user)).get("items").findValuesAsString("type");
  }

  private static Map<String, Object> homework(
      Caller teacher, UUID learnerId, @Nullable UUID userId) {
    var payload = new HashMap<String, Object>();
    payload.put("homework_id", UUID.randomUUID());
    payload.put("learner_id", learnerId);
    payload.put("learner_user_id", userId);
    payload.put("learner_name", "Invented Student");
    payload.put("owner_id", teacher.id());
    payload.put("title", "Past tense");
    payload.put("due_date", "2027-01-20");
    payload.put("grade", null);
    return payload;
  }
}
