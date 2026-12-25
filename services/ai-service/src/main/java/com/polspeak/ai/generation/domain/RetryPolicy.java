package com.polspeak.ai.generation.domain;

import java.time.Duration;

/**
 * How long a job waits for an unavailable provider or service.
 *
 * @param firstPause pause after the first failure; each further one is twice as long
 * @param failAfter how long after the first failure the job is given up
 */
public record RetryPolicy(Duration firstPause, Duration maxPause, Duration failAfter) {

  Duration pause(int failures) {
    Duration pause = firstPause.multipliedBy(1L << Math.min(failures, 20));
    return pause.compareTo(maxPause) < 0 ? pause : maxPause;
  }
}
