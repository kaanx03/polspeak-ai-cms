package com.polspeak.ai.budget.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Limits how many lessons a teacher requests in a short time, as {@link SlidingWindow} does. */
public interface JobLimiter {

  /** Counts the request and returns zero, or returns how long until one can be accepted. */
  Duration tryAccept(UUID teacher, Instant now);
}
