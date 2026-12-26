package com.polspeak.ai.generation.domain;

/** content-service does not answer. */
public class ContentUnavailableException extends RuntimeException {

  public ContentUnavailableException(Throwable cause) {
    super("content-service does not answer", cause);
  }
}
