package com.polspeak.classroom;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class ScheduleApiTest extends ApiTest {

  private static final String LESSONS = "/api/v1/schedule/lessons";
  private static final String MARCH = LESSONS + "?from=2027-03-01&to=2027-03-31";

  private final Caller teacher = Caller.teacher();

  private Map<String, Object> lesson(String studentId, String start, String end) {
    var lesson = new HashMap<String, Object>();
    lesson.put("student_id", studentId);
    lesson.put("title", "Speaking");
    lesson.put("date", "2027-03-15");
    lesson.put("start_time", start);
    lesson.put("end_time", end);
    lesson.put("time_zone", "Europe/Warsaw");
    lesson.put("notes", "Bring cards");
    return lesson;
  }

  @Test
  void overlappingLessonsAreListedAndHiddenFromStudents() {
    String id = createStudent(teacher, "Ada Example");
    String first = read(post(LESSONS, teacher, lesson(id, "16:00", "17:00"))).get("id").asString();
    var second = read(post(LESSONS, teacher, lesson(id, "16:30", "17:30")));

    assertThat(second.get("conflicts").get(0).asString()).isEqualTo(first);
    Caller student = signIn(teacher, id);
    var own = read(get(MARCH, student));
    assertThat(own).hasSize(2);
    assertThat(own.get(0).get("conflicts")).isEmpty();
    assertThat(own.get(0).has("notes")).isFalse();
  }

  @Test
  void aWeeklyTimeOfAProfileIsAProtectedLesson() {
    String id = createStudent(teacher, "Ada Example");
    var time =
        Map.of(
            "day", "MONDAY",
            "start_time", "17:00",
            "end_time", "18:00",
            "time_zone", "Europe/Warsaw");
    send(HttpMethod.PATCH, "/api/v1/students/" + id, teacher, Map.of("recurring_schedule", time));

    var next = read(get(LESSONS + "?from=2028-03-01&to=2028-03-31", teacher));

    assertThat(next).hasSize(4);
    assertThat(next.get(0).get("source").asString()).isEqualTo("PROFILE");
    assertThat(send(HttpMethod.DELETE, LESSONS + "/" + id, teacher, null)).hasStatus(409);
  }

  @Test
  void theRulesOfALessonAreChecked() {
    String id = createStudent(teacher, "Ada Example");

    assertThat(post(LESSONS, teacher, lesson(id, "18:00", "17:00"))).hasStatus(422);
    var nobody = lesson(id, "17:00", "18:00");
    nobody.remove("student_id");
    assertThat(post(LESSONS, teacher, nobody)).hasStatus(422);
    assertThat(post(LESSONS, Caller.teacher(), lesson(id, "17:00", "18:00"))).hasStatus(422);
    assertThat(get(LESSONS + "?from=2027-01-01&to=2028-02-01", teacher)).hasStatus(422);
  }

  @Test
  void aCompletedLessonIsRecordedOnce() {
    String id = createStudent(teacher, "Ada Example");
    String lessonId =
        read(post(LESSONS, teacher, lesson(id, "16:00", "17:00"))).get("id").asString();
    var entry =
        Map.of(
            "student_id", id,
            "lesson_id", lessonId,
            "date", "2027-03-15",
            "topic", "Travel",
            "duration", 60);

    assertThat(post("/api/v1/lesson-history", teacher, entry)).hasStatus(201);
    assertThat(post("/api/v1/lesson-history", teacher, entry)).hasStatus(409);

    assertThat(read(get(MARCH, teacher)).get(0).get("completed").asBoolean()).isTrue();
    assertThat(
            send(
                HttpMethod.DELETE,
                "/api/v1/lesson-history?lesson_id=" + lessonId,
                teacher,
                null))
        .hasStatus(204);
    assertThat(read(get("/api/v1/lesson-history", teacher))).isEmpty();
  }
}
