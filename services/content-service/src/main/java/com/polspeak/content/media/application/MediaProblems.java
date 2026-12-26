package com.polspeak.content.media.application;

import com.polspeak.common.web.ProblemException;
import org.springframework.http.HttpStatus;

/** Failures that several use cases share. */
final class MediaProblems {

  private MediaProblems() {}

  static ProblemException fileNotFound() {
    return new ProblemException(HttpStatus.NOT_FOUND, "The file was not found.");
  }

  static ProblemException folderNotFound() {
    return new ProblemException(HttpStatus.NOT_FOUND, "The folder was not found.");
  }
}
