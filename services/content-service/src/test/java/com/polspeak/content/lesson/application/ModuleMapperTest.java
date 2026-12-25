package com.polspeak.content.lesson.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.lesson.domain.LessonOrigin;
import com.polspeak.content.lesson.domain.LessonStatus;
import com.polspeak.content.lesson.domain.module.LessonModule;
import com.polspeak.content.lesson.domain.module.ModuleRulesTest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

class ModuleMapperTest {

  private final JsonMapper json =
      JsonMapper.builder().propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE).build();
  private final ModuleMapper mapper = new ModuleMapper(json);
  private final List<LessonModule> modules = ModuleRulesTest.complete();

  @Test
  void everyTypeSurvivesTheWayThroughTheApiClasses() {
    var api = mapper.toApi(modules);

    assertThat(api)
        .extracting(m -> m.getType())
        .containsExactlyElementsOf(modules.stream().map(LessonModule::type).toList());
    assertThat(mapper.toDomain(api)).isEqualTo(modules);
  }

  @Test
  void aCachedLessonIsReadBackUnchanged() {
    var lesson =
        new LessonSnapshot(
            UUID.randomUUID(),
            UUID.randomUUID(),
            CefrLevel.A1,
            "Title",
            "",
            null,
            LessonStatus.DRAFT,
            LessonOrigin.MANUAL,
            3,
            modules,
            2,
            Instant.parse("2027-01-01T10:00:00.123456Z"),
            Instant.parse("2027-01-02T10:00:00Z"));
    var serializer = new JacksonJsonRedisSerializer<>(json, LessonSnapshot.class);

    assertThat(serializer.deserialize(serializer.serialize(lesson))).isEqualTo(lesson);
  }
}
