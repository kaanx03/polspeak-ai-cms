package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class CurriculumApiTest extends AbstractApiTest {

  private static final String TOPICS = "/api/v1/curriculum/topics";

  private final String owner = teacher(UUID.randomUUID());

  private String createTopic(String title) {
    var result =
        send(
            HttpMethod.POST,
            TOPICS,
            owner,
            Map.of("level", "A2", "category", "GRAMMAR", "title", title));
    assertThat(result).hasStatus(201);
    return body(result).get("id").asString();
  }

  @Test
  void theListShowsEveryChangeAtOnce() {
    String id = createTopic("Past simple");
    createTopic("Articles");
    assertThat(body(send(HttpMethod.GET, TOPICS, owner, null)).findValuesAsString("title"))
        .containsExactly("Past simple", "Articles");

    send(HttpMethod.PATCH, TOPICS + "/" + id, owner, Map.of("title", "Past forms"));
    assertThat(body(send(HttpMethod.GET, TOPICS, owner, null)).findValuesAsString("title"))
        .containsExactly("Past forms", "Articles");

    assertThat(send(HttpMethod.DELETE, TOPICS + "/" + id, owner, null)).hasStatus(204);
    assertThat(body(send(HttpMethod.GET, TOPICS, owner, null)).findValuesAsString("title"))
        .containsExactly("Articles");
  }

  @Test
  void aTopicOfAnotherTeacherDoesNotExist() {
    String id = createTopic("Mine");
    String other = teacher(UUID.randomUUID());

    assertThat(send(HttpMethod.GET, TOPICS + "/" + id, other, null)).hasStatus(404);
    assertThat(send(HttpMethod.DELETE, TOPICS + "/" + id, other, null)).hasStatus(404);
    assertThat(body(send(HttpMethod.GET, TOPICS, other, null))).isEmpty();
  }

  @Test
  void onlyTeachersHaveACurriculum() {
    assertThat(send(HttpMethod.GET, TOPICS, student(UUID.randomUUID()), null)).hasStatus(403);
    assertThat(send(HttpMethod.GET, TOPICS, null, null)).hasStatus(401);
  }

  @Test
  void deletingATopicKeepsItsLessons() {
    String topic = createTopic("Gone soon");
    var lesson =
        body(
            send(
                HttpMethod.POST,
                "/api/v1/lessons",
                owner,
                Map.of("level", "A2", "title", "Kept", "topic_id", topic)));
    String path = "/api/v1/lessons/" + lesson.get("id").asString();
    assertThat(body(send(HttpMethod.GET, path, owner, null)).get("topic_title").asString())
        .isEqualTo("Gone soon");

    send(HttpMethod.DELETE, TOPICS + "/" + topic, owner, null);

    var kept = body(send(HttpMethod.GET, path, owner, null));
    assertThat(kept.get("topic_id").isNull()).isTrue();
    assertThat(kept.get("version")).isEqualTo(lesson.get("version"));
  }
}
