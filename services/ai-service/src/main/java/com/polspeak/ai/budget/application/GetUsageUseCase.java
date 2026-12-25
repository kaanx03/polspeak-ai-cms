package com.polspeak.ai.budget.application;

import com.polspeak.ai.budget.domain.TokenBuckets;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** What is left of a teacher's budget. */
@Service
public class GetUsageUseCase {

  /** The size of the budget, what is left and when it is full again. */
  public record Usage(long capacity, long remaining, int percent, Instant renewsAt) {}

  private final TokenBuckets buckets;
  private final Clock clock;

  GetUsageUseCase(TokenBuckets buckets, Clock clock) {
    this.buckets = buckets;
    this.clock = clock;
  }

  public Usage get(UUID teacher) {
    Instant now = clock.instant();
    long capacity = buckets.capacity();
    long remaining = buckets.available(teacher, now);
    int percent = capacity == 0 ? 0 : (int) (remaining * 100 / capacity);
    return new Usage(
        capacity, remaining, percent, now.plus(buckets.waitFor(teacher, capacity, now)));
  }
}
