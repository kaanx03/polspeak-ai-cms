package com.polspeak.content.lesson.application;

import com.polspeak.content.lesson.domain.comparison.ModuleChange;
import com.polspeak.content.lesson.domain.comparison.TextRun;
import java.util.List;
import java.util.OptionalDouble;

/**
 * What changed between two versions of a lesson.
 *
 * @param aiDraftKept the share of the words of the AI draft that the later version still has;
 *     nothing if the lesson does not come from the AI
 */
public record VersionComparison(
    int from,
    int to,
    List<FieldChange> fields,
    List<ModuleChange> modules,
    OptionalDouble aiDraftKept) {

  /** A part of a lesson outside its blocks. */
  public enum Field {
    TITLE,
    DESCRIPTION,
    LEVEL,
    TOPIC
  }

  /** The words of a field with their changes. */
  public record FieldChange(Field field, List<TextRun> text) {}
}
