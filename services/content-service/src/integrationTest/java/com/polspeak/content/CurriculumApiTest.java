package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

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

  private MvcTestResult require(String topic, String... prerequisites) {
    return send(
        HttpMethod.PATCH,
        TOPICS + "/" + topic,
        owner,
        Map.of("prerequisite_ids", List.of(prerequisites)));
  }

  private String next(String... covered) {
    var result =
        send(
            HttpMethod.POST,
            TOPICS + "/next",
            owner,
            Map.of("covered_topic_ids", List.of(covered)));
    assertThat(result).hasStatus(200);
    return body(result).path("topic").path("title").asString("");
  }

  @Test
  void prerequisitesDecideAboutTheNextTopic() {
    var perfect = createTopic("Present perfect");
    var past = createTopic("Past simple");
    assertThat(require(perfect, past)).hasStatus(200);

    assertThat(next()).isEqualTo("Past simple");
    assertThat(next(past)).isEqualTo("Present perfect");
    assertThat(next(past, perfect)).isEmpty();

    assertThat(send(HttpMethod.DELETE, TOPICS + "/" + past, owner, null)).hasStatus(204);
    assertThat(next()).isEqualTo("Present perfect");
    assertThat(
            body(send(HttpMethod.GET, TOPICS + "/" + perfect, owner, null)).get("prerequisite_ids"))
        .isEmpty();
  }

  @Test
  void aCircleIsRefusedAndNamed() {
    var one = createTopic("One");
    var two = createTopic("Two");
    var three = createTopic("Three");
    assertThat(require(two, one)).hasStatus(200);
    assertThat(require(three, two)).hasStatus(200);

    var refused = require(one, three);
    assertThat(refused).hasStatus(422);
    assertThat(body(refused).get("detail").asString()).contains("One → Three → Two → One");
    assertThat(body(send(HttpMethod.GET, TOPICS + "/" + one, owner, null)).get("prerequisite_ids"))
        .isEmpty();
    assertThat(require(one, one)).hasStatus(422);
    assertThat(require(one, UUID.randomUUID().toString())).hasStatus(422);
  }

  @Test
  void topicsWithoutALessonAreSuggestedInTheOrderOfTeaching() {
    var perfect = createTopic("Present perfect");
    var past = createTopic("Past simple");
    var travel = createTopic("Travel");
    assertThat(require(perfect, past)).hasStatus(200);
    var lesson =
        send(
            HttpMethod.POST,
            "/api/v1/lessons",
            owner,
            Map.of("level", "A2", "title", "On the road", "topic_id", travel));
    assertThat(lesson).hasStatus(201);

    assertThat(
            body(send(HttpMethod.GET, TOPICS + "/without-lesson", owner, null))
                .valueStream()
                .map(t -> t.get("title").asString()))
        .containsExactly("Past simple", "Present perfect");
  }
}
