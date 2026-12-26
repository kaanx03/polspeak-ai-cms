package com.polspeak.ai.generation.infrastructure;

import com.polspeak.ai.AiProperties;
import com.polspeak.ai.generation.application.RunGenerationUseCase;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Takes up deferred jobs again, and jobs whose worker has stopped. */
@Component
class DueGenerations {

  private static final int BATCH = 20;

  private final GenerationJobRepository jobs;
  private final RunGenerationUseCase run;
  private final AiProperties properties;
  private final Clock clock;
  // One at a time, and not on the thread that other timed tasks need.
  private final ExecutorService worker =
      Executors.newSingleThreadExecutor(Thread.ofVirtual().factory());

  DueGenerations(
      GenerationJobRepository jobs,
      RunGenerationUseCase run,
      AiProperties properties,
      Clock clock) {
    this.jobs = jobs;
    this.run = run;
    this.properties = properties;
    this.clock = clock;
  }

  @Scheduled(
      fixedDelayString = "${ai.generation.poll-interval:5s}",
      initialDelayString = "${ai.generation.poll-interval:5s}")
  void resume() {
    Instant now = clock.instant();
    Instant staleBefore = now.minus(properties.generation().staleAfter());
    jobs.findDue(now, staleBefore, Limit.of(BATCH))
        .forEach(id -> worker.execute(() -> run.run(id)));
  }

  @PreDestroy
  void stop() {
    worker.shutdownNow();
  }
}
