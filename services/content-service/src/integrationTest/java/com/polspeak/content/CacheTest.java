package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;

class CacheTest extends AbstractApiTest {

  private final String owner = teacher(UUID.randomUUID());

  private double gets(String cache, String result) {
    var metric =
        send(
            HttpMethod.GET,
            "/actuator/metrics/cache.gets?tag=cache:" + cache + "&tag=result:" + result,
            owner,
            null);
    assertThat(metric).hasStatus(200);
    return body(metric).get("measurements").get(0).get("value").asDouble();
  }

  @Test
  void aLessonIsCachedUntilItChanges() {
    var lesson = createLesson(owner, section("a"));
    String path = "/api/v1/lessons/" + lesson.get("id").asString();
    double hits = gets("lessons", "hit");
    double misses = gets("lessons", "miss");

    send(HttpMethod.GET, path, owner, null);
    var second = body(send(HttpMethod.GET, path, owner, null));
    assertThat(gets("lessons", "miss")).isEqualTo(misses + 1);
    assertThat(gets("lessons", "hit")).isEqualTo(hits + 1);
    assertThat(second.get("modules").get(0).get("title").asString()).isEqualTo("Start");

    send(
        HttpMethod.PATCH,
        path,
        owner,
        Map.of("version", lesson.get("version").asInt(), "title", "Changed"));
    assertThat(body(send(HttpMethod.GET, path, owner, null)).get("title").asString())
        .isEqualTo("Changed");
    assertThat(gets("lessons", "miss")).isEqualTo(misses + 2);
  }
}
