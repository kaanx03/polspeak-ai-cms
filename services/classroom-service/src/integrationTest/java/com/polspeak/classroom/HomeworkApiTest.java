package com.polspeak.classroom;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.classroom.homework.application.PublishDueSoonRemindersUseCase;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;

class HomeworkApiTest extends ApiTest {

  private final Caller teacher = Caller.teacher();
  private final Map<String, Object> answer = Map.of("files", List.of(), "note", "My answer");

  @Autowired private PublishDueSoonRemindersUseCase reminders;

  private String createHomework(String studentId) {
    var created =
        post("/api/v1/homework", teacher, Map.of("student_id", studentId, "title", "Essay"));
    assertThat(created).hasStatus(201);
    return "/api/v1/homework/" + read(created).get("id").asString();
  }

  @Test
  void isHandedInByTheStudentAndGradedByTheTeacher() {
    String id = createStudent(teacher, "Ada Example");
    String homework = createHomework(id);
    Caller student = signIn(teacher, id);

    assertThat(send(HttpMethod.PUT, homework + "/grade", teacher, Map.of("grade", "5")))
        .hasStatus(409);
    assertThat(post(homework + "/submission", teacher, answer)).hasStatus(403);
    assertThat(post(homework + "/submission", student, answer)).hasStatusOk();
    assertThat(send(HttpMethod.PUT, homework + "/grade", teacher, Map.of("grade", "5")))
        .hasStatusOk();
    assertThat(send(HttpMethod.DELETE, homework + "/submission", student, null))
        .hasStatus(409);
    assertThat(events.typesOf(teacher.id()))
        .endsWith("homework.submitted", "homework.graded");
  }

  @Test
  void anotherStudentDoesNotSeeIt() {
    String homework = createHomework(createStudent(teacher, "Ada Example"));
    Caller other = signIn(teacher, createStudent(teacher, "Bea Example"));

    assertThat(get(homework, other)).hasStatus(404);
    assertThat(post(homework + "/submission", other, answer)).hasStatus(404);
    assertThat(get(homework, Caller.teacher())).hasStatus(404);
  }

  @Test
  void anEmptySubmissionIsRefused() {
    String id = createStudent(teacher, "Ada Example");
    String homework = createHomework(id);

    assertThat(post(homework + "/submission", signIn(teacher, id), Map.of("files", List.of())))
        .hasStatus(422);
  }

  @Test
  void theReminderIsSentOnce() {
    String id = createStudent(teacher, "Ada Example");
    String homework = createHomework(id);
    var tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1).toString();
    send(HttpMethod.PATCH, homework, teacher, Map.of("due_date", tomorrow));

    reminders.publish();
    reminders.publish();

    assertThat(events.typesOf(teacher.id()))
        .filteredOn("homework.due-soon"::equals)
        .hasSize(1);
  }
}
