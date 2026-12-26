package com.polspeak.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;

public class MessageApiTest extends ApiTest {

  private static final String PATH = "/api/v1/messages";

  private final Caller teacher = Caller.teacher();
  private final Caller student = Caller.student();

  @Test
  void aTeacherAndTheirStudentExchangeMessages() {
    UUID learnerId = addStudent(teacher, student);

    MvcTestResult sent = write(teacher, learnerId, "<b>Hello</b>\n");
    write(student, learnerId, "Good morning");

    assertThat(sent).hasStatus(201);
    assertThat(read(sent).get("sender").asString()).isEqualTo("teacher");
    assertThat(read(sent).get("text").asString()).isEqualTo("<b>Hello</b>\n");
    JsonNode page = read(get(PATH + "?student_id=" + learnerId, student));
    assertThat(page.get("items").findValuesAsString("text"))
        .containsExactly("Good morning", "<b>Hello</b>\n");
    assertThat(events.pushes(learnerId)).isEqualTo(2);
  }

  @Test
  void othersCannotReachTheConversation() {
    UUID learnerId = addStudent(teacher, student);
    addStudent(teacher, Caller.student());

    for (Caller stranger : new Caller[] {Caller.teacher(), Caller.student()}) {
      assertThat(get(PATH + "?student_id=" + learnerId, stranger)).hasStatus(404);
      assertThat(write(stranger, learnerId, "Hello")).hasStatus(404);
      assertThat(post(PATH + "/read", stranger, Map.of("student_id", learnerId))).hasStatus(404);
      assertThat(get(PATH + "/unread-count?student_id=" + learnerId, stranger)).hasStatus(404);
    }
    assertThat(write(Caller.admin(), learnerId, "Hello")).hasStatus(403);
    assertThat(get(PATH + "/latest", student)).hasStatus(403);
    assertThat(get(PATH + "/unread-counts", student)).hasStatus(403);
  }

  @Test
  void unreadMessagesAreCountedUntilTheOtherPersonReadsThem() {
    UUID learnerId = addStudent(teacher, student);
    write(student, learnerId, "First");
    write(student, learnerId, "Second");
    write(teacher, learnerId, "Answer");

    JsonNode counts = read(get(PATH + "/unread-counts", teacher));
    assertThat(counts.get(learnerId.toString()).asLong()).isEqualTo(2);
    assertThat(unread(student, learnerId)).isEqualTo(1);

    assertThat(post(PATH + "/read", teacher, Map.of("student_id", learnerId))).hasStatus(204);

    assertThat(unread(teacher, learnerId)).isZero();
    assertThat(unread(student, learnerId)).isEqualTo(1);
  }

  @Test
  void theLatestMessageOfEveryConversationIsListed() {
    UUID first = addStudent(teacher, null);
    UUID second = addStudent(teacher, null);
    write(teacher, first, "Old");
    write(teacher, first, "New");
    write(teacher, second, "Other");

    JsonNode latest = read(get(PATH + "/latest", teacher));

    assertThat(latest.findValuesAsString("text")).containsExactly("Other", "New");
  }

  @Test
  void anEmptyOrTooLongMessageIsRefused() {
    UUID learnerId = addStudent(teacher, student);

    assertThat(write(teacher, learnerId, "  \n ")).hasStatus(400);
    assertThat(write(teacher, learnerId, "a".repeat(4001))).hasStatus(400);
  }

  @Test
  void aMessageCanCarryFilesAndClearingReportsThem() {
    UUID learnerId = addStudent(teacher, student);
    UUID fileId = UUID.randomUUID();
    var file = Map.of("name", "voice.webm", "url", "/api/v1/media/files/" + fileId);

    var sent = post(PATH, student, Map.of("student_id", learnerId, "files", List.of(file)));
    assertThat(sent).hasStatus(201);
    write(teacher, learnerId, "Thank you");
    JsonNode items = read(get(PATH + "?student_id=" + learnerId, teacher)).get("items");
    assertThat(items.get(1).get("text").asString()).isEmpty();
    assertThat(items.get(1).get("files").get(0).get("name").asString()).isEqualTo("voice.webm");

    var foreign = Map.of("name", "a", "url", "https://example.org/a.pdf");
    assertThat(post(PATH, student, Map.of("student_id", learnerId, "files", List.of(foreign))))
        .hasStatus(400);

    String conversation = PATH + "?student_id=" + learnerId;
    assertThat(send(HttpMethod.DELETE, conversation, student, null)).hasStatus(403);
    assertThat(send(HttpMethod.DELETE, conversation, Caller.teacher(), null)).hasStatus(404);
    assertThat(send(HttpMethod.DELETE, conversation, teacher, null)).hasStatus(204);
    assertThat(read(get(conversation, teacher)).get("total").asInt()).isZero();
    assertThat(events.payloads("conversation.cleared", learnerId))
        .singleElement()
        .extracting("fileIds")
        .isEqualTo(List.of(fileId));
  }

  @Test
  void deletingAStudentRemovesTheConversation() {
    UUID learnerId = addStudent(teacher, student);
    write(teacher, learnerId, "Hello");

    deleteStudent(teacher, learnerId, student);

    assertThat(get(PATH + "?student_id=" + learnerId, teacher)).hasStatus(404);
    assertThat(read(get(PATH + "/latest", teacher)).size()).isZero();
  }

  private MvcTestResult write(Caller sender, UUID learnerId, String text) {
    return post(PATH, sender, Map.of("student_id", learnerId, "text", text));
  }

  private long unread(Caller reader, UUID learnerId) {
    return read(get(PATH + "/unread-count?student_id=" + learnerId, reader)).get("count").asLong();
  }
}
