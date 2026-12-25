package com.polspeak.content.lesson.api;

import com.polspeak.content.lesson.domain.LessonContentException;
import com.polspeak.content.lesson.domain.LessonStateException;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Answers broken lesson rules. Ordered before the general handler of failures. */
@RestControllerAdvice
@Order(0)
class LessonErrorAdvice {

  private static final int MOST_ERRORS = 100;

  @ExceptionHandler
  ProblemDetail content(LessonContentException problem) {
    var body =
        ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, problem.getMessage());
    body.setProperty("errors", problem.problems().stream().limit(MOST_ERRORS).toList());
    return body;
  }

  @ExceptionHandler
  ProblemDetail state(LessonStateException problem) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, problem.getMessage());
  }
}
