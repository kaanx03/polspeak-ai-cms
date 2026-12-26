package com.polspeak.content.media.api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.util.unit.DataSize;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Says how large a file may be. Ordered before the general handler of failures. */
@RestControllerAdvice
@Order(0)
class UploadLimitAdvice {

  private final DataSize largest;

  UploadLimitAdvice(@Value("${spring.servlet.multipart.max-file-size}") DataSize largest) {
    this.largest = largest;
  }

  @ExceptionHandler
  ProblemDetail tooLarge(MaxUploadSizeExceededException problem) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONTENT_TOO_LARGE,
        "The file is too large. It can have up to " + largest.toMegabytes() + " MB.");
  }
}
