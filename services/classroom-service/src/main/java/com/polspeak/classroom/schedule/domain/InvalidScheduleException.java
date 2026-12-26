package com.polspeak.classroom.schedule.domain;

/** A lesson or history entry breaks a rule. */
public class InvalidScheduleException extends RuntimeException {

  public InvalidScheduleException(String message) {
    super(message);
  }
}
