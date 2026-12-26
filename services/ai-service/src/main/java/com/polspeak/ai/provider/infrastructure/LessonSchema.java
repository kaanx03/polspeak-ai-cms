package com.polspeak.ai.provider.infrastructure;

import com.polspeak.ai.module.domain.LessonContent;
import com.polspeak.ai.module.domain.LessonModule;
import com.polspeak.ai.module.domain.ModuleType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The JSON shape asked from a model: one property for each requested module. It uses only what
 * providers support in strict mode: every property is required, and no others are allowed. Ids and
 * files are not part of it.
 */
final class LessonSchema {

  private static final Map<String, Object> TEXT = Map.of("type", "string");
  private static final Map<String, Object> YES_NO = Map.of("type", "boolean");

  private final JsonMapper json;

  LessonSchema(JsonMapper json) {
    this.json = json;
  }

  String of(List<ModuleType> types) {
    var properties = new LinkedHashMap<String, Object>();
    properties.put("title", TEXT);
    properties.put("description", TEXT);
    types.forEach(type -> properties.put(type.key(), module(type)));
    return json.writeValueAsString(object(properties));
  }

  /**
   * Reads an answer.
   *
   * @throws IllegalArgumentException if it does not have the shape
   */
  LessonContent read(String answer, List<ModuleType> types) {
    try {
      JsonNode root = json.readTree(answer);
      List<LessonModule> modules = new ArrayList<>();
      for (ModuleType type : types) {
        if (!(root.get(type.key()) instanceof ObjectNode module)) {
          throw new IllegalArgumentException("The answer has no " + type.key() + ".");
        }
        module.put("type", type.key());
        if (type == ModuleType.MATCHING) {
          module.put("matching_type", "WORD_DEFINITION");
        }
        modules.add(json.treeToValue(module, LessonModule.class).withId(type.key() + "-1"));
      }
      return new LessonContent(
          root.path("title").asString(""), root.path("description").asString(""), modules);
    } catch (JacksonException e) {
      throw new IllegalArgumentException("The answer is not the requested JSON.", e);
    }
  }

  private static Map<String, Object> module(ModuleType type) {
    return switch (type) {
      case SECTION -> object(Map.of("title", TEXT));
      case TEXT -> object(Map.of("text", TEXT));
      case FILL_IN_BLANK ->
          object(
              ordered(
                  "text",
                  TEXT,
                  "blanks",
                  list(object(ordered("answer", TEXT, "alternatives", list(TEXT))))));
      case INLINE_CHOICE -> {
        var gap = object(ordered("options", list(TEXT), "correct_option", TEXT));
        yield object(
            ordered(
                "title",
                TEXT,
                "sentences",
                list(object(ordered("text", TEXT, "blanks", list(gap))))));
      }
      case QUIZ ->
          object(
              ordered(
                  "question",
                  TEXT,
                  "options",
                  list(object(ordered("text", TEXT, "correct", YES_NO)))));
      case TRUE_FALSE ->
          object(
              ordered(
                  "title",
                  TEXT,
                  "statements",
                  list(object(ordered("statement", TEXT, "is_true", YES_NO)))));
      case MATCHING -> object(Map.of("pairs", list(object(ordered("left", TEXT, "right", TEXT)))));
      case VOCABULARY ->
          object(
              ordered(
                  "title", TEXT, "items", list(object(ordered("word", TEXT, "definition", TEXT)))));
    };
  }

  /** Models write the properties in this order, so a text comes before its answers. */
  private static Map<String, Object> ordered(
      String first, Object firstType, String second, Object secondType) {
    var properties = new LinkedHashMap<String, Object>();
    properties.put(first, firstType);
    properties.put(second, secondType);
    return properties;
  }

  private static Map<String, Object> object(Map<String, Object> properties) {
    var schema = new LinkedHashMap<String, Object>();
    schema.put("type", "object");
    schema.put("properties", properties);
    schema.put("required", List.copyOf(properties.keySet()));
    schema.put("additionalProperties", false);
    return schema;
  }

  private static Map<String, Object> list(Object items) {
    return ordered("type", "array", "items", items);
  }
}
