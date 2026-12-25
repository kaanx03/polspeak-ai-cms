package com.polspeak.classroom.student.domain;

/** The student already has a login. */
public class LoginExistsException extends RuntimeException {

  public LoginExistsException() {
    super("This student already has a login.");
  }
}
