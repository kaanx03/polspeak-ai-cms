package com.polspeak.ai.generation.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.ModuleType;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class GenerationJobTest {

  private static final Instant START = Instant.parse("2027-01-01T00:00:00Z");
  private static final Duration STALE = Duration.ofMinutes(5);
  private static final RetryPolicy RETRIES =
      new RetryPolicy(Duration.ofSeconds(10), Duration.ofMinutes(2), Duration.ofMinutes(15));

  private final GenerationJob job =
      new GenerationJob(
          UUID.randomUUID(),
          UUID.randomUUID(),
          new GenerationSettings(
              CefrLevel.B1,
              UUID.randomUUID(),
              LessonLength.SHORT,
              List.of(ModuleType.TEXT, ModuleType.QUIZ),
              null),
          START);

  @Test
  void aRunningJobIsTakenOverOnlyWhenItStandsStill() {
    assertThat(job.canBeTaken(START, STALE)).isTrue();
    job.take(START);

    assertThat(job.canBeTaken(START.plusSeconds(299), STALE)).isFalse();
    assertThat(job.canBeTaken(START.plusSeconds(301), STALE)).isTrue();
  }

  @Test
  void aFinishedJobIsNotTakenAgain() {
    job.complete(START);

    assertThat(job.canBeTaken(START.plus(Duration.ofDays(1)), STALE)).isFalse();
  }

  @Test
  void pausesGrowUntilTheTimeLimit() {
    assertThat(job.defer(RETRIES, START)).isTrue();
    assertThat(job.getNextTryAt()).isEqualTo(START.plusSeconds(10));
    assertThat(job.defer(RETRIES, START.plusSeconds(10))).isTrue();
    assertThat(job.getNextTryAt()).isEqualTo(START.plusSeconds(30));
    assertThat(job.defer(RETRIES, START.plus(Duration.ofMinutes(15)))).isFalse();
  }

  @Test
  void keepsTheChosenKindsInOrder() {
    assertThat(job.settings().moduleTypes()).containsExactly(ModuleType.TEXT, ModuleType.QUIZ);
  }

  @Test
  void packingStopsAtTheFirstSnippetThatDoesNotFit() {
    var packer = new InOrderContextPacker();

    assertThat(packer.pack(List.of("aaaa", "bbbbbbbb", "c"), 10)).containsExactly("aaaa");
  }
}
