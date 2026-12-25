package com.polspeak.ai;

import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.ServiceTokens;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The service with a real PostgreSQL and Redis, without Kafka. */
@SpringBootTest(
    properties = {
      "polspeak.events.enabled=false",
      "ai.generation.poll-interval=1h",
      "AI_DB_PASSWORD=unused",
      "AI_SERVICE_SECRET=unused"
    })
@AutoConfigureMockMvc
@Import(AbstractApiTest.TestBeans.class)
abstract class AbstractApiTest {

  private static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:18.7-alpine");
  private static final GenericContainer<?> REDIS =
      new GenericContainer<>(DockerImageName.parse("redis:8.6-alpine")).withExposedPorts(6379);

  static {
    POSTGRES.start();
    REDIS.start();
  }

  /** An event as it was published. */
  record Published(String type, UUID key, UUID ownerId, Object payload) {}

  static final class RecordingPublisher implements EventPublisher {

    final List<Published> events = new CopyOnWriteArrayList<>();

    @Override
    public void publish(String type, UUID key, UUID ownerId, Object payload) {
      events.add(new Published(type, key, ownerId, payload));
    }

    List<Published> of(UUID key) {
      return events.stream().filter(e -> e.key().equals(key)).toList();
    }
  }

  @TestConfiguration
  static class TestBeans {

    /** A token is {@code ROLE:user-id}. */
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
    RecordingPublisher recordingPublisher() {
      return new RecordingPublisher();
    }
  }

  @DynamicPropertySource
  static void containers(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.data.redis.host", REDIS::getHost);
    registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
  }

  @Autowired protected MockMvcTester mvc;
  @Autowired protected JsonMapper json;
  @Autowired protected RecordingPublisher publisher;
  @MockitoBean protected ServiceTokens serviceTokens;

  static String teacher() {
    return "TEACHER:" + UUID.randomUUID();
  }

  static UUID idOf(String token) {
    return UUID.fromString(token.substring(token.indexOf(':') + 1));
  }

  MvcTestResult send(HttpMethod method, String path, String token, Object content) {
    var request = mvc.method(method).uri(path);
    if (token != null) {
      request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
    if (content != null) {
      request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(content));
    }
    return request.exchange();
  }

  JsonNode body(MvcTestResult result) {
    return json.readTree(result.getResponse().getContentAsByteArray());
  }
}
