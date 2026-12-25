package com.polspeak.common.web;

import java.time.Duration;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

/** An expected failure with a message for the reader, answered as problem details (RFC 9457). */
public final class ProblemException extends ErrorResponseException {

  public ProblemException(HttpStatus status, String detail) {
    super(status);
    setDetail(detail);
  }

  /** Too many attempts; the caller learns when to come back. */
  public static ProblemException tooManyRequests(String detail, Duration retryAfter) {
    var problem = new ProblemException(HttpStatus.TOO_MANY_REQUESTS, detail);
    long seconds = Math.max(1, retryAfter.plusMillis(999).toSeconds());
    problem.getHeaders().set("Retry-After", Long.toString(seconds));
    return problem;
  }

  @Override
  public String getMessage() {
    return getStatusCode() + ": " + getBody().getDetail();
  }
}
