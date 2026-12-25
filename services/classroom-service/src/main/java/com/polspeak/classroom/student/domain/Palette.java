package com.polspeak.classroom.student.domain;

import java.util.List;
import java.util.UUID;

/** Colours for students and groups that were created without one. */
final class Palette {

  private static final List<String> COLORS =
      List.of("#6366f1", "#ec4899", "#f59e0b", "#10b981", "#3b82f6", "#8b5cf6", "#ef4444");

  private Palette() {}

  static String colorFor(UUID id) {
    return COLORS.get(Math.floorMod(id.hashCode(), COLORS.size()));
  }
}
