package com.polspeak.content.lesson.domain;

import org.jspecify.annotations.Nullable;

/**
 * Something that is wrong with a lesson. A problem of a module names its position, starting at 1,
 * its id and its type; a problem of the lesson itself has none of the three.
 */
public record ModuleProblem(
    @Nullable Integer position,
    @Nullable String moduleId,
    @Nullable String type,
    String field,
    String message) {

  static ModuleProblem ofLesson(String field, String message) {
    return new ModuleProblem(null, null, null, field, message);
  }

  /** The problem as a sentence for the reader. */
  public String sentence() {
    return position == null ? message : "Module " + position + " (" + type + "): " + message;
  }
}
