package com.polspeak.content.lesson.domain;

import java.util.List;

/** The content of a lesson breaks rules. The first problem serves as the message. */
public class LessonContentException extends RuntimeException {

  private final transient List<ModuleProblem> problems;

  LessonContentException(List<ModuleProblem> problems) {
    super(problems.getFirst().sentence());
    this.problems = List.copyOf(problems);
  }

  public List<ModuleProblem> problems() {
    return problems;
  }
}
