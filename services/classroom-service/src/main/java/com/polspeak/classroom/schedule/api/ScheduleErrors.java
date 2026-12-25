package com.polspeak.classroom.schedule.api;

import com.polspeak.classroom.schedule.domain.InvalidScheduleException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE) // before the handler for unexpected failures
class ScheduleErrors {

  @ExceptionHandler
  ProblemDetail invalid(InvalidScheduleException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }
}
