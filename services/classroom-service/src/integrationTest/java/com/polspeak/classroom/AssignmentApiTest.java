package com.polspeak.classroom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;

import com.polspeak.classroom.assignment.domain.LessonContent;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import tools.jackson.databind.JsonNode;

class AssignmentApiTest extends ApiTest {

  private static final String ASSIGNMENTS = "/api/v1/assignments";

  private final Caller teacher = Caller.teacher();
  private final UUID lessonId = UUID.randomUUID();

  @Autowired private List<EventHandler> handlers;

  private void lesson(boolean published) {
    doReturn(Optional.of(new LessonContent.Summary(lessonId, teacher.id(), "Travel", published)))
        .when(content)
        .find(lessonId, teacher.id());
  }

  private Map<String, Object> assignment(String studentId) {
    return Map.of("lesson_content_id", lessonId.toString(), "student_id", studentId);
  }

  @Test
  void assigningAndWithdrawingCanBeRepeated() {
    String id = createStudent(teacher, "Ada Example");
    lesson(true);

    assertThat(send(HttpMethod.PUT, ASSIGNMENTS, teacher, assignment(id))).hasStatusOk();
    assertThat(send(HttpMethod.PUT, ASSIGNMENTS, teacher, assignment(id))).hasStatusOk();
    String withdraw = ASSIGNMENTS + "?lesson_id=" + lessonId + "&student_id=" + id;
    assertThat(send(HttpMethod.DELETE, withdraw, teacher, null)).hasStatus(204);
    assertThat(send(HttpMethod.DELETE, withdraw, teacher, null)).hasStatus(204);

    assertThat(events.typesOf(teacher.id()))
        .containsExactly("learner.created", "lesson.assigned", "lesson.unassigned");
  }

  @Test
  void onlyAnOwnPublishedLessonCanBeAssigned() {
    String id = createStudent(teacher, "Ada Example");

    doReturn(Optional.empty()).when(content).find(any(), any());
    assertThat(send(HttpMethod.PUT, ASSIGNMENTS, teacher, assignment(id))).hasStatus(404);
    lesson(false);
    assertThat(send(HttpMethod.PUT, ASSIGNMENTS, teacher, assignment(id))).hasStatus(422);
    doThrow(new LessonContent.UnavailableException(new IllegalStateException()))
        .when(content)
        .find(any(), any());
    assertThat(send(HttpMethod.PUT, ASSIGNMENTS, teacher, assignment(id))).hasStatus(503);
    assertThat(send(HttpMethod.PUT, ASSIGNMENTS, Caller.teacher(), assignment(id)))
        .hasStatus(404);
  }

  @Test
  void anArchivedLessonBecomesUnavailableForTheStudent() {
    String id = createStudent(teacher, "Ada Example");
    lesson(true);
    send(HttpMethod.PUT, ASSIGNMENTS, teacher, assignment(id));
    Caller student = signIn(teacher, id);

    deliver("lesson.archived");

    var own = read(get(ASSIGNMENTS, student));
    assertThat(own).hasSize(1);
    assertThat(own.get(0).get("available").asBoolean()).isFalse();
  }

  private void deliver(String type) {
    JsonNode payload =
        json.valueToTree(
            Map.of("lesson_id", lessonId.toString(), "owner_id", teacher.id().toString()));
    var event =
        new EventEnvelope<>(
            UUID.randomUUID(), type, 1, Instant.now(), "content-service", teacher.id(), payload);
    handlers.stream().filter(h -> h.types().contains(type)).forEach(h -> h.handle(event));
  }
}
