package com.polspeak.ai.budget.domain;

/** How many units of the budget a token costs. */
public record TokenCost(long inputWeight, long outputWeight) {

  public long of(long inputTokens, long outputTokens) {
    return inputTokens * inputWeight + outputTokens * outputWeight;
  }
}
