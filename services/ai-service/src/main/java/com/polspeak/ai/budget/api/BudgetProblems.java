package com.polspeak.ai.budget.api;

import com.polspeak.ai.budget.domain.BudgetSpentException;
import com.polspeak.ai.budget.domain.BudgetUnavailableException;
import com.polspeak.ai.budget.domain.JobLimitReachedException;
import com.polspeak.ai.budget.domain.ReservationTooLargeException;
import com.polspeak.common.web.ProblemException;
import java.time.Duration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class BudgetProblems {

  @ExceptionHandler
  ResponseEntity<ProblemDetail> spent(BudgetSpentException e) {
    return tooMany(e.getMessage(), e.retryAfter());
  }

  @ExceptionHandler
  ResponseEntity<ProblemDetail> limited(JobLimitReachedException e) {
    return tooMany(e.getMessage(), e.retryAfter());
  }

  @ExceptionHandler
  ProblemDetail tooLarge(ReservationTooLargeException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail unavailable(BudgetUnavailableException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
  }

  private static ResponseEntity<ProblemDetail> tooMany(String detail, Duration wait) {
    var problem = ProblemException.tooManyRequests(detail, wait);
    return ResponseEntity.status(problem.getStatusCode())
        .headers(problem.getHeaders())
        .body(problem.getBody());
  }
}
