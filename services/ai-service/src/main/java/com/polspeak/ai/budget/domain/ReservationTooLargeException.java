package com.polspeak.ai.budget.domain;

/** The request costs more than the budget can ever hold. */
public class ReservationTooLargeException extends RuntimeException {

  public ReservationTooLargeException() {
    super("This request needs more than the whole AI budget. Ask for something shorter.");
  }
}
