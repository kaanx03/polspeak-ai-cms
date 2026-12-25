package com.polspeak.ai.module.domain;

import java.util.List;

/** What a model has written: a title, a short description and the modules. */
public record LessonContent(String title, String description, List<LessonModule> modules) {

  public LessonContent {
    modules = Texts.items(modules);
  }

  /** The same lesson without extra whitespace and repeated options. */
  public LessonContent repaired() {
    return new LessonContent(
        String.valueOf(Texts.tidy(title)),
        String.valueOf(Texts.tidy(description)),
        modules.stream().map(LessonModule::repaired).toList());
  }
}
