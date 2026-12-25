package com.polspeak.ai.provider.infrastructure;

import com.polspeak.ai.provider.domain.LessonModel;
import com.polspeak.ai.provider.domain.LessonPrompt;
import com.polspeak.ai.provider.domain.ModelOutputException;
import com.polspeak.ai.provider.domain.ModelReply;
import com.polspeak.ai.provider.domain.ProviderUnavailableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Gives a call a time limit, and stops calling a provider that keeps failing. */
final class GuardedLessonModel implements LessonModel, AutoCloseable {

  private final LessonModel next;
  private final TimeLimiter timeLimiter;
  private final CircuitBreaker circuitBreaker;
  private final ExecutorService calls = Executors.newVirtualThreadPerTaskExecutor();

  GuardedLessonModel(LessonModel next, Duration timeout) {
    this.next = next;
    this.timeLimiter = TimeLimiter.of(TimeLimiterConfig.custom().timeoutDuration(timeout).build());
    this.circuitBreaker =
        CircuitBreaker.of(
            "lesson-model",
            CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(2)
                .ignoreExceptions(ModelOutputException.class)
                .build());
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
    try {
      return circuitBreaker.executeCallable(
          () -> timeLimiter.executeFutureSupplier(() -> calls.submit(() -> next.generate(prompt))));
    } catch (ModelOutputException | ProviderUnavailableException e) {
      throw e;
    } catch (CallNotPermittedException e) {
      throw new ProviderUnavailableException("The AI provider keeps failing.", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ProviderUnavailableException("The call was interrupted.", e);
    } catch (Exception e) {
      throw new ProviderUnavailableException("The AI provider did not answer.", e);
    }
  }

  @Override
  public void close() {
    calls.shutdownNow();
  }
}
