package com.polspeak.content.lesson.domain.comparison;

import java.util.List;

/**
 * What happened to one block.
 *
 * @param text the words with their changes; without changes if only settings or files differ
 */
public record ModuleChange(String moduleId, String type, Kind kind, List<TextRun> text) {

  /** A moved block can have changed words too. */
  public enum Kind {
    ADDED,
    REMOVED,
    MOVED,
    CHANGED
  }
}
