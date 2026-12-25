package com.polspeak.ai.provider.domain;

import java.util.regex.Pattern;

/** Removes e-mail addresses and phone numbers. */
public final class PersonalData {

  private static final Pattern EMAIL =
      Pattern.compile("[\\p{L}0-9._%+-]+@[\\p{L}0-9-]+(?:\\.[\\p{L}0-9-]+)+");

  /** At least seven digits, possibly with a plus, spaces, dots, dashes or brackets. */
  private static final Pattern PHONE =
      Pattern.compile("(?<![\\p{L}0-9])\\+?\\(?\\d(?:[ .()/-]{0,2}\\d){6,}(?![\\p{L}0-9])");

  private PersonalData() {}

  public static String remove(String text) {
    String withoutEmail = EMAIL.matcher(text).replaceAll("[removed]");
    return PHONE.matcher(withoutEmail).replaceAll("[removed]");
  }
}
