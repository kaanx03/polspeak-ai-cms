package com.polspeak.classroom.homework.domain;

/** A submission without a file and without a note. */
public class EmptySubmissionException extends RuntimeException {

  public EmptySubmissionException() {
    super("Add a file or a note before handing in.");
  }
}
