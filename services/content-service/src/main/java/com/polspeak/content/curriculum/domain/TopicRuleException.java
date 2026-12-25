package com.polspeak.content.curriculum.domain;

/** A topic breaks a rule. */
public class TopicRuleException extends RuntimeException {

  public TopicRuleException(String message) {
    super(message);
  }
}
