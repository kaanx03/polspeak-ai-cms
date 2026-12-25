package com.polspeak.classroom.homework.api;

import com.polspeak.classroom.homework.domain.EmptySubmissionException;
import com.polspeak.classroom.homework.domain.HomeworkStateException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE) // before the handler for unexpected failures
class HomeworkErrors {

  @ExceptionHandler
  ProblemDetail wrongState(HomeworkStateException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
  }

  @ExceptionHandler
  ProblemDetail empty(EmptySubmissionException e) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, e.getMessage());
  }
}
