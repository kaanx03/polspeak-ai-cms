package com.polspeak.content;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The whole service with a real PostgreSQL and Redis; events are recorded instead of sent. */
@SpringBootTest(properties = "polspeak.events.enabled=false")
@AutoConfigureMockMvc
@Import(AbstractApiTest.TestBeans.class)
abstract class AbstractApiTest {

  // Started once and shared by all test classes; Testcontainers removes them at the end.
  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:18.7-alpine");
  private static final GenericContainer<?> REDIS =
      new GenericContainer<>("redis:8.6-alpine").withExposedPorts(6379);

  static {
    POSTGRES.start();
    REDIS.start();
  }

  /** Files of the tests, apart from those of a service that runs on the same computer. */
  protected static final Path FILES = Path.of("build", "test-files");

  @DynamicPropertySource
  static void containers(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("polspeak.files.folder", FILES::toString);
    registry.add("spring.data.redis.host", REDIS::getHost);
    registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
  }

  @Autowired protected MockMvcTester mvc;
  @Autowired protected JsonMapper json;
  @Autowired protected RecordedEvents events;

  @TestConfiguration(proxyBeanMethods = false)
  static class TestBeans {

    /** A token is "ROLE.user id", so that each test can be anyone. */
    @Bean
    JwtDecoder jwtDecoder() {
      return token -> {
        String[] parts = token.split("\\.", 2);
        return Jwt.withTokenValue(token)
            .header("alg", "none")
            .subject(parts[1])
            .claim("role", parts[0])
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(60))
            .build();
      };
    }

    @Bean
    @Primary
    RecordedEvents recordedEvents() {
      return new RecordedEvents();
    }
  }

  protected static String teacher(UUID id) {
    return "TEACHER." + id;
  }

  protected static String student(UUID id) {
    return "STUDENT." + id;
  }

  protected MvcTestResult send(
      HttpMethod method, String path, @Nullable String token, @Nullable Object body) {
    var request = mvc.method(method).uri(path);
    if (token != null) {
      request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
    if (body != null) {
      request =
          request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
    }
    return request.exchange();
  }

  protected JsonNode body(MvcTestResult result) {
    return json.readTree(result.getResponse().getContentAsByteArray());
  }

  protected static Map<String, Object> section(String id) {
    return Map.of("id", id, "type", "section", "title", "Start");
  }

  protected JsonNode createLesson(String token, Object... modules) {
    var result =
        send(
            HttpMethod.POST,
            "/api/v1/lessons",
            token,
            Map.of("level", "B1", "title", "A lesson", "modules", List.of(modules)));
    org.assertj.core.api.Assertions.assertThat(result).hasStatus(201);
    return body(result);
  }

  protected MvcTestResult publish(String token, JsonNode lesson) {
    return send(
        HttpMethod.POST,
        "/api/v1/lessons/" + lesson.get("id").asString() + "/publish",
        token,
        Map.of("version", lesson.get("version").asInt()));
  }
}
