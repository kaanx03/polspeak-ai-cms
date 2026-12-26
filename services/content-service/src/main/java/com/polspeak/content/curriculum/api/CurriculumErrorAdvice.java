package com.polspeak.content.curriculum.api;

import com.polspeak.content.curriculum.domain.TopicRuleException;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Answers broken topic rules. Ordered before the general handler of failures. */
@RestControllerAdvice
@Order(0)
class CurriculumErrorAdvice {

  @ExceptionHandler
  ProblemDetail broken(TopicRuleException problem) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, problem.getMessage());
  }
}
