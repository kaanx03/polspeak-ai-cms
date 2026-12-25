package com.polspeak.ai.budget.domain;

import java.time.Duration;

/** The budget does not cover the next call yet. */
public class BudgetSpentException extends RuntimeException {

  private final Duration wait;

  public BudgetSpentException(Duration wait) {
    super("The daily AI budget is used up. You can try again in " + Waits.describe(wait) + ".");
    this.wait = wait;
  }

  public Duration retryAfter() {
    return wait;
  }
}
