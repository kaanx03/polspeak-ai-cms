package com.polspeak.ai.provider.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.polspeak.ai.budget.InMemoryBuckets;
import com.polspeak.ai.budget.domain.BudgetSpentException;
import com.polspeak.ai.budget.domain.TokenCost;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonContent;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class DecoratorsTest {

  private static final Instant NOW = Instant.parse("2027-01-01T00:00:00Z");
  private static final LessonPrompt PROMPT =
      LessonPrompt.lesson(CefrLevel.B1, List.of(ModuleType.TEXT), "Food", List.of(), null, 1000);
  private static final TokenCost COST = new TokenCost(1, 5);

  private final InMemoryBuckets buckets = new InMemoryBuckets(20_000);
  private final UUID teacher = UUID.randomUUID();
  private final AtomicInteger calls = new AtomicInteger();

  @Test
  void onlyTheUsedPartOfTheReservationIsKept() {
    budgeted(model(this::reply)).generate(PROMPT);

    assertThat(buckets.available(teacher, NOW)).isEqualTo(10_000 - 600);
  }

  @Test
  void aCallWithoutAnAnswerCostsNothing() {
    var down =
        budgeted(
            model(() -> {
              throw new ProviderUnavailableException("down");
            }));

    assertThatThrownBy(() -> down.generate(PROMPT))
        .isInstanceOf(ProviderUnavailableException.class);
    assertThat(buckets.available(teacher, NOW)).isEqualTo(10_000);
  }

  @Test
  void aSpentBudgetStopsTheCallBeforeTheProvider() {
    buckets.reserve(teacher, 9_000, NOW);

    assertThatThrownBy(() -> budgeted(model(this::reply)).generate(PROMPT))
        .isInstanceOf(BudgetSpentException.class);
    assertThat(calls).hasValue(0);
  }

  @Test
  void aSlowProviderCountsAsUnavailable() {
    LessonModel slow =
        model(() -> {
          try {
            Thread.sleep(5_000);
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
          }
          return reply();
        });

    try (var guarded = new GuardedLessonModel(slow, Duration.ofMillis(50))) {
      assertThatThrownBy(() -> guarded.generate(PROMPT))
          .isInstanceOf(ProviderUnavailableException.class);
    }
  }

  @Test
  void aProviderThatKeepsFailingIsNotCalledAnyMore() {
    LessonModel failing =
        model(() -> {
          throw new ProviderUnavailableException("down");
        });

    try (var guarded = new GuardedLessonModel(failing, Duration.ofSeconds(5))) {
      for (int i = 0; i < 8; i++) {
        assertThatThrownBy(() -> guarded.generate(PROMPT))
            .isInstanceOf(ProviderUnavailableException.class);
      }
    }
    assertThat(calls).hasValue(5);
  }

  private LessonModel budgeted(LessonModel model) {
    return new BudgetedLessonModel(model, buckets, COST, Clock.fixed(NOW, ZoneOffset.UTC), teacher);
  }

  private ModelReply reply() {
    return new ModelReply("test", new LessonContent("t", "d", List.of()), 100, 100);
  }

  private LessonModel model(Supplier<ModelReply> answer) {
    return new LessonModel() {
      @Override
      public String provider() {
        return "test";
      }

      @Override
      public String model() {
        return "test";
      }

      @Override
      public ModelReply generate(LessonPrompt prompt) {
        calls.incrementAndGet();
        return answer.get();
      }
    };
  }
}
