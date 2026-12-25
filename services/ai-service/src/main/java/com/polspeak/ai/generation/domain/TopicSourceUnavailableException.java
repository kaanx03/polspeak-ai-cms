package com.polspeak.ai.generation.domain;

/** content-service does not answer. */
public class TopicSourceUnavailableException extends RuntimeException {

  public TopicSourceUnavailableException(Throwable cause) {
    super("The topics cannot be read", cause);
  }
}
