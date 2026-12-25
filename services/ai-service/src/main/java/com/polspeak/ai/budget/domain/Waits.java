package com.polspeak.ai.budget.domain;

import java.time.Duration;

/** Says a waiting time in words. */
public final class Waits {

  private Waits() {}

  /** Rounded up to whole minutes, for example "4 hours 48 minutes". */
  public static String describe(Duration wait) {
    long minutes = Math.max(1, wait.plusSeconds(59).toMinutes());
    long hours = minutes / 60;
    long rest = minutes % 60;
    if (hours == 0) {
      return count(rest, "minute");
    }
    return rest == 0 ? count(hours, "hour") : count(hours, "hour") + " " + count(rest, "minute");
  }

  private static String count(long number, String unit) {
    return number + " " + unit + (number == 1 ? "" : "s");
  }
}
