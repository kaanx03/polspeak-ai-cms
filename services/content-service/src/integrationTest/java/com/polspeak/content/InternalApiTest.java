package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class InternalApiTest extends AbstractApiTest {

  private static final String SERVICE = "SERVICE." + UUID.randomUUID();

  private final UUID owner = UUID.randomUUID();

  @Test
  void anotherServiceReadsFactsAboutALessonOfTheNamedOwner() {
    String path =
        "/internal/lessons/"
            + createLesson(teacher(owner), section("a")).get("id").asString()
            + "/summary?owner_id=";

    var found = send(HttpMethod.GET, path + owner, SERVICE, null);
    assertThat(found).hasStatus(200);
    assertThat(body(found).get("status").asString()).isEqualTo("DRAFT");
    assertThat(send(HttpMethod.GET, path + UUID.randomUUID(), SERVICE, null)).hasStatus(404);
    assertThat(send(HttpMethod.GET, path + owner, teacher(owner), null)).hasStatus(403);
  }

  @Test
  void anotherServiceReadsATopic() {
    var topic =
        body(
            send(
                HttpMethod.POST,
                "/api/v1/curriculum/topics",
                teacher(owner),
                Map.of("level", "C1", "category", "READING", "title", "Essays")));
    String path = "/internal/topics/" + topic.get("id").asString() + "?owner_id=";

    var found = send(HttpMethod.GET, path + owner, SERVICE, null);
    assertThat(body(found).get("title").asString()).isEqualTo("Essays");
    assertThat(send(HttpMethod.GET, path + UUID.randomUUID(), SERVICE, null)).hasStatus(404);
  }
}
