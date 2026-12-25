package com.polspeak.ai.editor.api;

import com.polspeak.ai.api.model.ModuleDto;
import com.polspeak.ai.module.domain.LessonModule;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Modules of the domain are written like those of the API, so JSON carries them across. */
@Component
class ModuleMapper {

  private final JsonMapper json;

  ModuleMapper(JsonMapper json) {
    this.json = json;
  }

  LessonModule toDomain(ModuleDto dto) {
    ObjectNode node = json.valueToTree(dto);
    node.put("type", dto.getType());
    return json.treeToValue(node, LessonModule.class);
  }

  ModuleDto toDto(LessonModule module) {
    return json.treeToValue(json.valueToTree(module), ModuleDto.class);
  }
}
