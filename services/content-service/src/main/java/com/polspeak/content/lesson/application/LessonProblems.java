package com.polspeak.content.lesson.application;

import com.polspeak.common.web.ProblemException;
import org.springframework.http.HttpStatus;

/** Failures that several use cases share. */
final class LessonProblems {

  private LessonProblems() {}

  /** Also the answer for a lesson of someone else, so that its existence is not revealed. */
  static ProblemException notFound() {
    return new ProblemException(HttpStatus.NOT_FOUND, "The lesson was not found.");
  }

  static ProblemException versionNotFound() {
    return new ProblemException(HttpStatus.NOT_FOUND, "This version of the lesson was not found.");
  }

  static ProblemException unknownTopic() {
    return new ProblemException(HttpStatus.UNPROCESSABLE_CONTENT, "The topic does not exist.");
  }
}
