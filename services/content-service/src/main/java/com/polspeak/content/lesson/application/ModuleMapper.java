package com.polspeak.content.lesson.application;

import com.polspeak.content.api.model.ModuleDto;
import com.polspeak.content.lesson.domain.module.LessonModule;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converts between the modules of the API and of the domain. Both describe the same JSON, so the
 * conversion goes through it.
 */
@Component
public class ModuleMapper {

  private static final TypeReference<List<ModuleDto>> API = new TypeReference<>() {};
  private static final TypeReference<List<LessonModule>> DOMAIN = new TypeReference<>() {};

  private final JsonMapper json;

  ModuleMapper(JsonMapper json) {
    this.json = json;
  }

  public List<LessonModule> toDomain(List<ModuleDto> modules) {
    var present = modules.stream().filter(Objects::nonNull).toList();
    return json.readValue(json.writerFor(API).writeValueAsBytes(present), DOMAIN);
  }

  public List<ModuleDto> toApi(List<LessonModule> modules) {
    return json.readValue(json.writerFor(DOMAIN).writeValueAsBytes(modules), API);
  }
}
