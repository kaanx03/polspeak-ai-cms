package com.polspeak.notification;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.notification.directory.DirectoryEventHandler;
import com.polspeak.notification.notification.NotificationEventHandler;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Requests as a given user, and events as other services send them. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("lab")
@Import(TestBeans.class)
public abstract class ApiTest {

  @Autowired private MockMvcTester mvc;
  @Autowired private JsonMapper json;
  @Autowired private DirectoryEventHandler directory;
  @Autowired private NotificationEventHandler notifier;
  @Autowired protected RecordingEvents events;

  /** A signed-in user of the tests. */
  protected record Caller(String role, UUID id) {
    public static Caller teacher(UUID id) {
      return new Caller("TEACHER", id);
    }

    static Caller teacher() {
      return teacher(UUID.randomUUID());
    }

    public static Caller student(UUID id) {
      return new Caller("STUDENT", id);
    }

    static Caller student() {
      return student(UUID.randomUUID());
    }

    static Caller admin() {
      return new Caller("ADMIN", UUID.randomUUID());
    }
  }

  protected MvcTestResult send(
      HttpMethod method, String path, @Nullable Caller caller, @Nullable Object body) {
    var request = mvc.method(method).uri(path);
    if (caller != null) {
      request.header(
          HttpHeaders.AUTHORIZATION, "Bearer " + TestBeans.token(caller.role(), caller.id()));
    }
    if (body != null) {
      request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }
    return request.exchange();
  }

  protected MvcTestResult get(String path, @Nullable Caller caller) {
    return send(HttpMethod.GET, path, caller, null);
  }

  protected MvcTestResult post(String path, @Nullable Caller caller, @Nullable Object body) {
    return send(HttpMethod.POST, path, caller, body);
  }

  protected JsonNode read(MvcTestResult result) {
    return json.readTree(result.getResponse().getContentAsByteArray());
  }

  /** A student of a teacher, with or without a login. */
  protected UUID addStudent(Caller teacher, @Nullable Caller login) {
    UUID learnerId = UUID.randomUUID();
    var payload = new HashMap<String, Object>();
    payload.put("learner_id", learnerId);
    payload.put("owner_id", teacher.id());
    payload.put("user_id", login == null ? null : login.id());
    payload.put("display_name", "Invented Student");
    deliver(directory, "learner.created", teacher.id(), payload);
    return learnerId;
  }

  protected void deleteStudent(Caller teacher, UUID learnerId, Caller login) {
    deliver(
        directory,
        "learner.deleted",
        teacher.id(),
        Map.of("learner_id", learnerId, "owner_id", teacher.id(), "user_id", login.id()));
  }

  protected void happened(String type, @Nullable UUID ownerId, Map<String, ?> payload) {
    deliver(notifier, type, ownerId, payload);
  }

  private void deliver(
      EventHandler handler, String type, @Nullable UUID ownerId, Map<String, ?> payload) {
    handler.handle(
        new EventEnvelope<>(
            UUID.randomUUID(), type, 1, Instant.now(), "test", ownerId, json.valueToTree(payload)));
  }
}
