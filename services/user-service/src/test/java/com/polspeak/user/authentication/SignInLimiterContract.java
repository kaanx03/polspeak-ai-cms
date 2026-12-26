package com.polspeak.user.authentication;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.user.UserProperties.SignInLimits;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** What every implementation has to do, whether it counts in memory or in Redis. */
public abstract class SignInLimiterContract {

  protected static final SignInLimits LIMITS =
      new SignInLimits(Duration.ofMinutes(10), Duration.ofMinutes(15), 5, 10);

  private final Instant start = Instant.now();

  protected abstract SignInLimiter limiter();

  @Test
  void pausesAnAccountAfterFiveFailures() {
    for (int second : new int[] {0, 60, 120, 300}) {
      limiter().failed("five@example.org", "10.0.0.1", start.plusSeconds(second));
    }
    Instant fifth = start.plusSeconds(540);
    assertThat(limiter().remainingPause("five@example.org", "10.0.0.9", fifth)).isZero();

    limiter().failed("five@example.org", "10.0.0.1", fifth);

    assertThat(limiter().remainingPause("five@example.org", "10.0.0.9", fifth))
        .isBetween(Duration.ofMinutes(14), Duration.ofMinutes(15));
    assertThat(limiter().remainingPause("other@example.org", "10.0.0.9", fifth)).isZero();
  }

  @Test
  void doesNotPauseWhenTheFirstFailureHasLeftTheWindow() {
    for (int second : new int[] {0, 200, 400, 590, 605}) {
      limiter().failed("slow@example.org", "10.0.1.1", start.plusSeconds(second));
    }
    assertThat(limiter().remainingPause("slow@example.org", "10.0.1.1", start.plusSeconds(605)))
        .isZero();
  }

  @Test
  void pausesAnAddressThatFailsOnTenAccounts() {
    for (int i = 1; i <= 9; i++) {
      limiter().failed("user" + i + "@example.org", "10.0.2.1", start);
      limiter().failed("user" + i + "@example.org", "10.0.2.1", start);
    }
    assertThat(limiter().remainingPause("new@example.org", "10.0.2.1", start)).isZero();

    limiter().failed("user10@example.org", "10.0.2.1", start);

    assertThat(limiter().remainingPause("new@example.org", "10.0.2.1", start)).isPositive();
  }

  @Test
  void aSuccessClearsTheFailuresOfTheAccount() {
    for (int i = 0; i < 4; i++) {
      limiter().failed("ok@example.org", "10.0.3.1", start);
    }
    limiter().succeeded("ok@example.org");
    limiter().failed("ok@example.org", "10.0.3.1", start);

    assertThat(limiter().remainingPause("ok@example.org", "10.0.3.1", start)).isZero();
  }
}
