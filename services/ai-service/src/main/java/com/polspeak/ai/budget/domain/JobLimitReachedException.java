package com.polspeak.ai.budget.domain;

import java.time.Duration;

/** Too many lessons were requested in a short time. */
public class JobLimitReachedException extends RuntimeException {

  private final Duration wait;

  public JobLimitReachedException(Duration wait) {
    super(
        "You have requested many lessons in a short time. You can request the next one in "
            + Waits.describe(wait)
            + ".");
    this.wait = wait;
  }

  public Duration retryAfter() {
    return wait;
  }
}
