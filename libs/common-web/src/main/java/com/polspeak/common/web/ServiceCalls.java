package com.polspeak.common.web;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;
import java.util.function.Function;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Calls other services by name, with the token of this service. Each called service has a circuit
 * breaker: after repeated failures it is not asked for a while, so that nobody waits in vain.
 */
public class ServiceCalls {

  private static final int REMEMBERED_CALLS = 10;
  private static final int CALLS_BEFORE_JUDGING = 5;
  private static final int TRIAL_CALLS = 2;

  private final RestClient client;
  private final CircuitBreakerRegistry breakers;

  ServiceCalls(RestClient client, Duration pause) {
    this.client = client;
    this.breakers =
        CircuitBreakerRegistry.of(
            CircuitBreakerConfig.custom()
                .slidingWindowSize(REMEMBERED_CALLS)
                .minimumNumberOfCalls(CALLS_BEFORE_JUDGING)
                .permittedNumberOfCallsInHalfOpenState(TRIAL_CALLS)
                .waitDurationInOpenState(pause)
                // The service works; it only does not like the request.
                .ignoreException(ServiceCalls::isAnswer)
                .build());
  }

  /**
   * Sends one request to the address {@code http://service/...}.
   *
   * @throws HttpClientErrorException if the service refuses the request
   * @throws ServiceUnavailableException if there is no answer
   */
  public <T> T call(String service, Function<RestClient, T> request) {
    CircuitBreaker breaker = breakers.circuitBreaker(service);
    try {
      return breaker.executeSupplier(() -> request.apply(client));
    } catch (RuntimeException e) {
      if (isAnswer(e)) {
        throw e;
      }
      throw new ServiceUnavailableException(service, e);
    }
  }

  /** A refused token is a problem between the services and not an answer to the request. */
  private static boolean isAnswer(Throwable e) {
    return e instanceof HttpClientErrorException
        && !(e instanceof HttpClientErrorException.Unauthorized)
        && !(e instanceof HttpClientErrorException.Forbidden);
  }
}
