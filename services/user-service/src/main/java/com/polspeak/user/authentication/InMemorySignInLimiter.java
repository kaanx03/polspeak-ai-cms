package com.polspeak.user.authentication;

import com.polspeak.user.UserProperties.SignInLimits;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Counts within one copy of the service. Used without Redis. */
class InMemorySignInLimiter implements SignInLimiter {

  // Invented addresses must not fill the memory; the oldest entry is dropped first.
  private static final int MAX_ENTRIES = 10_000;

  private final SignInLimits limits;
  private final Map<String, SlidingWindow<Long>> accounts = bounded();
  private final Map<String, SlidingWindow<String>> addresses = bounded();
  private final Map<String, Instant> pausedUntil = new HashMap<>();
  private long sequence;

  InMemorySignInLimiter(SignInLimits limits) {
    this.limits = limits;
  }

  @Override
  public synchronized Duration remainingPause(String email, String address, Instant now) {
    pausedUntil.values().removeIf(until -> !until.isAfter(now));
    Instant account = pausedUntil.getOrDefault("account:" + email, now);
    Instant source = pausedUntil.getOrDefault("address:" + address, now);
    return Duration.between(now, account.isAfter(source) ? account : source);
  }

  @Override
  public synchronized void failed(String email, String address, Instant now) {
    int failures =
        accounts
            .computeIfAbsent(email, _ -> new SlidingWindow<>(limits.window()))
            .add(sequence++, now);
    if (failures >= limits.failuresPerAccount()) {
      pausedUntil.put("account:" + email, now.plus(limits.pause()));
    }
    int failedAccounts =
        addresses
            .computeIfAbsent(address, _ -> new SlidingWindow<>(limits.window()))
            .add(email, now);
    if (failedAccounts >= limits.accountsPerAddress()) {
      pausedUntil.put("address:" + address, now.plus(limits.pause()));
    }
  }

  @Override
  public synchronized void succeeded(String email) {
    accounts.remove(email);
  }

  private static <V> Map<String, V> bounded() {
    return new LinkedHashMap<>() {
      @Override
      protected boolean removeEldestEntry(Map.Entry<String, V> eldest) {
        return size() > MAX_ENTRIES;
      }
    };
  }
}
