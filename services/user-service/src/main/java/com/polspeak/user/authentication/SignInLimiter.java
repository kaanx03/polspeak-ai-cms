package com.polspeak.user.authentication;

import java.time.Duration;
import java.time.Instant;

/** Pauses sign-ins after repeated failures of one account or from one address. */
public interface SignInLimiter {

  /** How long the account or the address still has to wait. Zero means it may try. */
  Duration remainingPause(String email, String address, Instant now);

  void failed(String email, String address, Instant now);

  /** Forgets the failures of the account, but not those of the address. */
  void succeeded(String email);
}
