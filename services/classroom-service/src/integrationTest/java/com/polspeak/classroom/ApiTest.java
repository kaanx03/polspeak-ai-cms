package com.polspeak.classroom;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.classroom.assignment.domain.LessonContent;
import com.polspeak.classroom.student.domain.LearnerAccounts;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(
    properties = {
      "CLASSROOM_DB_PASSWORD=unused",
      "CLASSROOM_SERVICE_SECRET=unused",
      "polspeak.events.enabled=false",
      "polspeak.homework.reminder-cron=-"
    })
@AutoConfigureMockMvc
@Import(ApiTest.Doubles.class)
abstract class ApiTest {

  @ServiceConnection
  static final PostgreSQLContainer DATABASE = new PostgreSQLContainer("postgres:18.7-alpine");

  static {
    DATABASE.start();
  }

  @Autowired private MockMvcTester mvc;
  @Autowired protected JsonMapper json;
  @Autowired RecordingEvents events;

  @MockitoBean protected LearnerAccounts accounts;
  @MockitoBean protected LessonContent content;

  /** A token reads "ROLE:user-id". */
  @TestConfiguration
  static class Doubles {

    @Bean
    JwtDecoder jwtDecoder() {
      return token -> {
        int colon = token.indexOf(':');
        return Jwt.withTokenValue(token)
            .header("alg", "none")
            .subject(token.substring(colon + 1))
            .claim("role", token.substring(0, colon))
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(600))
            .build();
      };
    }

    @Bean
    @Primary
    RecordingEvents recordingEvents() {
      return new RecordingEvents();
    }
  }

  protected record Caller(String role, UUID id) {
    static Caller teacher() {
      return new Caller("TEACHER", UUID.randomUUID());
    }

    static Caller student(UUID id) {
      return new Caller("STUDENT", id);
    }

    static Caller admin() {
      return new Caller("ADMIN", UUID.randomUUID());
    }
  }

  protected MvcTestResult send(HttpMethod method, String path, Caller caller, Object body) {
    var request = mvc.method(method).uri(path);
    if (caller != null) {
      request.header(HttpHeaders.AUTHORIZATION, "Bearer " + caller.role() + ":" + caller.id());
    }
    if (body != null) {
      request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }
    return request.exchange();
  }

  protected MvcTestResult get(String path, Caller caller) {
    return send(HttpMethod.GET, path, caller, null);
  }

  protected MvcTestResult post(String path, Caller caller, Object body) {
    return send(HttpMethod.POST, path, caller, body);
  }

  protected JsonNode read(MvcTestResult result) {
    return json.readTree(result.getResponse().getContentAsByteArray());
  }

  protected String createStudent(Caller teacher, String name) {
    MvcTestResult created =
        post("/api/v1/students", teacher, Map.of("name", name, "level", "B1"));
    assertThat(created).hasStatus(201);
    return read(created).get("id").asString();
  }

  /** Creates the login of a student and returns the student as a caller. */
  protected Caller signIn(Caller teacher, String studentId) {
    UUID userId = UUID.randomUUID();
    org.mockito.Mockito.when(
            accounts.create(
                org.mockito.ArgumentMatchers.eq(UUID.fromString(studentId)),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyString()))
        .thenReturn(new LearnerAccounts.Account(userId, "learner@example.org"));
    var login = Map.of("email", "learner@example.org", "password", "invented-password");
    assertThat(post("/api/v1/students/" + studentId + "/account", teacher, login))
        .hasStatus(201);
    return Caller.student(userId);
  }
}
