package com.polspeak.ai.budget.domain;

/** The budget cannot be checked, so nothing may be spent. */
public class BudgetUnavailableException extends RuntimeException {

  public BudgetUnavailableException(Throwable cause) {
    super("AI generation is not available because the budget cannot be checked.", cause);
  }
}
