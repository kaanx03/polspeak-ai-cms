package com.polspeak.ai.generation.application;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.generation.domain.LessonLength;

/** How long an answer for a lesson may be. */
final class LessonTokens {

  private LessonTokens() {}

  static int of(LessonLength length, AiProperties properties) {
    var call = properties.call();
    return switch (length) {
      case SHORT -> call.shortLessonTokens();
      case NORMAL -> call.normalLessonTokens();
      case LONG -> call.longLessonTokens();
    };
  }
}
