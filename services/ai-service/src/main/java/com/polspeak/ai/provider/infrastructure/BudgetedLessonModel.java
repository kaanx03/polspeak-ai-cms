package com.polspeak.ai.provider.infrastructure;

import com.polspeak.ai.budget.domain.BudgetSpentException;
import com.polspeak.ai.budget.domain.TokenBuckets;
import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ModelReply;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;

/** Reserves the largest possible cost before a call and returns the difference afterwards. */
final class BudgetedLessonModel implements LessonModel {

  private final LessonModel next;
  private final TokenBuckets buckets;
  private final TokenCost cost;
  private final Clock clock;
  private final UUID teacher;

  BudgetedLessonModel(
      LessonModel next, TokenBuckets buckets, TokenCost cost, Clock clock, UUID teacher) {
    this.next = next;
    this.buckets = buckets;
    this.cost = cost;
    this.clock = clock;
    this.teacher = teacher;
  }

  @Override
  public String provider() {
    return next.provider();
  }

  @Override
  public String model() {
    return next.model();
  }

  @Override
  public ModelReply generate(LessonPrompt prompt) {
    long reserved = prompt.largestCost(cost);
    Duration wait = buckets.reserve(teacher, reserved, clock.instant());
    if (!wait.isZero()) {
      throw new BudgetSpentException(wait);
    }
    long used = 0; // a call without an answer costs the teacher nothing
    try {
      ModelReply reply = next.generate(prompt);
      used = cost.of(reply.inputTokens(), reply.outputTokens());
      return reply;
    } catch (ModelOutputException e) {
      used = cost.of(e.inputTokens(), e.outputTokens());
      throw e;
    } finally {
      buckets.giveBack(teacher, Math.max(0, reserved - used), clock.instant());
    }
  }
}
