package com.polspeak.ai.provider.domain;

/** The provider refused, cut off the answer or returned something else than a lesson. */
public class ModelOutputException extends RuntimeException {

  private final long inputTokens;
  private final long outputTokens;

  public ModelOutputException(String message, long inputTokens, long outputTokens) {
    super(message);
    this.inputTokens = inputTokens;
    this.outputTokens = outputTokens;
  }

  public long inputTokens() {
    return inputTokens;
  }

  public long outputTokens() {
    return outputTokens;
  }
}
