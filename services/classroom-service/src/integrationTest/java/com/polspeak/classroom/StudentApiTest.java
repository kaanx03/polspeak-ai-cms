package com.polspeak.classroom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.polspeak.classroom.student.domain.LearnerAccounts;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class StudentApiTest extends ApiTest {

  private final Caller teacher = Caller.teacher();

  @Test
  void onlyATeacherMayCreateStudents() {
    var student = Map.of("name", "Ada Example", "level", "B1");

    assertThat(post("/api/v1/students", null, student)).hasStatus(401);
    assertThat(post("/api/v1/students", Caller.admin(), student)).hasStatus(403);
    assertThat(post("/api/v1/students", Caller.student(UUID.randomUUID()), student))
        .hasStatus(403);
  }

  @Test
  void aForeignStudentDoesNotExist() {
    String id = createStudent(teacher, "Ada Example");

    assertThat(get("/api/v1/students/" + id, Caller.teacher())).hasStatus(404);
    assertThat(send(HttpMethod.DELETE, "/api/v1/students/" + id, Caller.teacher(), null))
        .hasStatus(404);
  }

  @Test
  void aStudentReadsTheOwnProfileWithoutNotes() {
    String id = createStudent(teacher, "Ada Example");
    send(HttpMethod.PATCH, "/api/v1/students/" + id, teacher, Map.of("notes", "Shy"));
    Caller student = signIn(teacher, id);

    var profile = get("/api/v1/students/by-user/" + student.id(), student);

    assertThat(profile).hasStatusOk();
    assertThat(read(profile).has("notes")).isFalse();
    assertThat(read(get("/api/v1/students/" + id, teacher)).get("notes").asString())
        .isEqualTo("Shy");
    String other = createStudent(teacher, "Bea Example");
    assertThat(get("/api/v1/students/" + other, student)).hasStatus(404);
  }

  @Test
  void aPatchClearsOnlyWhatIsSentAsNull() {
    String id = createStudent(teacher, "Ada Example");
    String path = "/api/v1/students/" + id;
    send(HttpMethod.PATCH, path, teacher, Map.of("phone", "123", "notes", "Shy"));
    var clear = new HashMap<String, Object>();
    clear.put("phone", null);

    var changed = read(send(HttpMethod.PATCH, path, teacher, clear));

    assertThat(changed.get("phone").isNull()).isTrue();
    assertThat(changed.get("notes").asString()).isEqualTo("Shy");
  }

  @Test
  void theProfileStaysWhenTheLoginCannotBeCreated() {
    String id = createStudent(teacher, "Ada Example");
    var login = Map.of("email", "ada@example.org", "password", "invented-password");
    String path = "/api/v1/students/" + id + "/account";

    when(accounts.create(any(), any(), any(), any()))
        .thenThrow(new LearnerAccounts.EmailInUseException());
    assertThat(post(path, teacher, login)).hasStatus(409);
    org.mockito.Mockito.reset(accounts);
    when(accounts.create(any(), any(), any(), any()))
        .thenThrow(new LearnerAccounts.UnavailableException(new IllegalStateException()));
    assertThat(post(path, teacher, login)).hasStatus(503);

    assertThat(get("/api/v1/students/" + id, teacher)).hasStatusOk();
    assertThat(events.typesOf(teacher.id())).containsExactly("learner.created");
  }

  @Test
  void anAnnouncedChangeIsOnlyOneOfNameOrLogin() {
    String id = createStudent(teacher, "Ada Example");
    signIn(teacher, id);
    send(HttpMethod.PATCH, "/api/v1/students/" + id, teacher, Map.of("level", "C1"));
    send(HttpMethod.PATCH, "/api/v1/students/" + id, teacher, Map.of("name", "Ada Sample"));

    assertThat(events.typesOf(teacher.id()))
        .containsExactly("learner.created", "learner.account-linked", "learner.updated");
  }

  @Test
  void deletingAStudentRemovesEverythingOfTheStudent() {
    String id = createStudent(teacher, "Ada Example");
    post("/api/v1/homework", teacher, Map.of("student_id", id, "title", "Essay"));
    post(
        "/api/v1/schedule/lessons",
        teacher,
        Map.of(
            "student_id", id,
            "title", "Speaking",
            "date", "2027-03-15",
            "start_time", "17:00",
            "end_time", "18:00",
            "time_zone", "Europe/Warsaw"));

    assertThat(send(HttpMethod.DELETE, "/api/v1/students/" + id, teacher, null)).hasStatus(204);

    assertThat(read(get("/api/v1/homework", teacher))).isEmpty();
    assertThat(read(get("/api/v1/schedule/lessons?from=2027-03-15&to=2027-03-15", teacher)))
        .isEmpty();
    assertThat(events.typesOf(teacher.id())).endsWith("learner.deleted");
  }

  @Test
  void deletingAGroupKeepsItsStudents() {
    var group = post("/api/v1/groups", teacher, Map.of("name", "Evening", "level", "B1"));
    assertThat(group).hasStatus(201);
    String groupId = read(group).get("id").asString();
    String id = createStudent(teacher, "Ada Example");
    send(HttpMethod.PATCH, "/api/v1/students/" + id, teacher, Map.of("group_id", groupId));

    assertThat(send(HttpMethod.DELETE, "/api/v1/groups/" + groupId, teacher, null))
        .hasStatus(204);

    assertThat(read(get("/api/v1/students/" + id, teacher)).get("group_id").isNull()).isTrue();
  }

  @Test
  void anUnknownGroupIsRefused() {
    var student =
        Map.of("name", "Ada Example", "level", "B1", "group_id", UUID.randomUUID().toString());

    assertThat(post("/api/v1/students", teacher, student)).hasStatus(422);
  }
}
