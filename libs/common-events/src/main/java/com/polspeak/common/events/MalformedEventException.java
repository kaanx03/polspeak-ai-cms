package com.polspeak.common.events;

/** The event cannot be understood, so repeating the attempt is pointless. */
public class MalformedEventException extends RuntimeException {

  public MalformedEventException() {
    super("The event has no id or type");
  }
}
