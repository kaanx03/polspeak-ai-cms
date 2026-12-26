package com.polspeak.content.lesson.domain;

/** The lesson is not in a state that allows the request, or has changed in the meantime. */
public class LessonStateException extends RuntimeException {

  LessonStateException(String message) {
    super(message);
  }
}
