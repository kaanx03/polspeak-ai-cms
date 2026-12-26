package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "polspeak.demo-data=true")
class DemoDataTest extends AbstractApiTest {

  private static final String OWNER =
      teacher(UUID.fromString("00000000-0000-4000-8000-000000000001"));

  @Autowired private List<ApplicationRunner> demoData;

  @Test
  void theDemonstrationDataIsCreatedOnce() throws Exception {
    for (var runner : demoData) {
      runner.run(new DefaultApplicationArguments());
    }

    assertThat(body(send(HttpMethod.GET, "/api/v1/curriculum/topics", OWNER, null))).hasSize(30);
    var lessons = body(send(HttpMethod.GET, "/api/v1/lessons", OWNER, null));
    assertThat(lessons.get("total").asInt()).isEqualTo(6);
    assertThat(lessons.get("items").findValuesAsString("status")).contains("PUBLISHED", "DRAFT");
    var files = body(send(HttpMethod.GET, "/api/v1/media/files", OWNER, null));
    assertThat(files.findValuesAsString("type")).containsExactlyInAnyOrder("PDF", "IMAGE", "AUDIO");
  }
}
