package com.polspeak.user.authentication;

class InMemorySignInLimiterTest extends SignInLimiterContract {

  private final SignInLimiter limiter = new InMemorySignInLimiter(LIMITS);

  @Override
  protected SignInLimiter limiter() {
    return limiter;
  }
}
