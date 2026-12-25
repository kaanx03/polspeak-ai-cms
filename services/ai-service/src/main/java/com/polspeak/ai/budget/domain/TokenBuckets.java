package com.polspeak.ai.budget.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** The budgets of all teachers, with the rules of {@link TokenBucket}. */
public interface TokenBuckets {

  long capacity();

  long available(UUID teacher, Instant now);

  Duration waitFor(UUID teacher, long amount, Instant now);

  Duration reserve(UUID teacher, long amount, Instant now);

  void giveBack(UUID teacher, long amount, Instant now);
}
