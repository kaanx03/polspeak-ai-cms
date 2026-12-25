package com.polspeak.classroom.student.domain;

/** Information about a student or group breaks a rule. */
public class InvalidStudentException extends RuntimeException {

  public InvalidStudentException(String message) {
    super(message);
  }
}
