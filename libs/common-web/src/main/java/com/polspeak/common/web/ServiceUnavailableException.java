package com.polspeak.common.web;

/**
 * Another service gave no usable answer, or is not asked at the moment because it keeps failing.
 */
public class ServiceUnavailableException extends RuntimeException {

  public ServiceUnavailableException(String service, Throwable cause) {
    super(service + " is not available", cause);
  }
}
