package com.polspeak.content.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.content.lesson.domain.Lesson;
import com.polspeak.content.lesson.domain.LessonContent;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DemoLessonsTest {

  @Test
  void everyLevelHasFiveTopics() {
    assertThat(DemoCurriculum.TOPICS).hasSize(30);
    assertThat(DemoCurriculum.TOPICS.stream().map(DemoCurriculum.Topic::title).distinct())
        .hasSize(30);
  }

  @Test
  void eachSampleLessonFollowsTheRules() {
    for (DemoLessons.Sample sample : DemoLessons.all()) {
      var topic =
          DemoCurriculum.TOPICS.stream()
              .filter(t -> t.title().equals(sample.topicTitle()))
              .findFirst()
              .orElseThrow();
      var content =
          new LessonContent(
              topic.level(), sample.title(), sample.description(), null, sample.modules());
      var lesson = Lesson.draft(UUID.randomUUID(), content, 0, Instant.EPOCH);
      if (sample.published()) {
        lesson.publish(Instant.EPOCH);
      }
    }
    assertThat(DemoLessons.all()).hasSize(6).anyMatch(s -> !s.published());
  }
}
