package com.polspeak.classroom.homework.domain;

/** The homework is not in a state that allows the action. */
public class HomeworkStateException extends RuntimeException {

  public HomeworkStateException(String message) {
    super(message);
  }
}
