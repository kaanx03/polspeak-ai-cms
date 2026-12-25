package com.polspeak.common.web;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every failure into problem details that never contain technical information. */
@RestControllerAdvice
public class ProblemHandler extends ResponseEntityExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(ProblemHandler.class);

  /** One invalid field of a request. */
  public record InvalidField(String field, String message) {}

  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    List<InvalidField> errors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(e -> new InvalidField(snakeCase(e.getField()), message(e)))
            .sorted((a, b) -> a.field().compareTo(b.field()))
            .toList();
    ProblemDetail body = ex.getBody();
    body.setDetail(
        errors.isEmpty()
            ? "Some of the information is not valid."
            : errors.getFirst().field() + " " + errors.getFirst().message());
    body.setProperty("errors", errors);
    return handleExceptionInternal(ex, body, headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleHttpMessageNotReadable(
      HttpMessageNotReadableException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    var body = ProblemDetail.forStatusAndDetail(status, "The request could not be read.");
    return handleExceptionInternal(ex, body, headers, status, request);
  }

  /** Parameters of an address, and lists in a body, are checked separately from other bodies. */
  @ExceptionHandler
  ProblemDetail invalidParameters(ConstraintViolationException ex) {
    List<InvalidField> errors =
        ex.getConstraintViolations().stream()
            .map(v -> new InvalidField(snakeCase(withoutMethod(v)), v.getMessage()))
            .sorted((a, b) -> a.field().compareTo(b.field()))
            .toList();
    var body =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            errors.isEmpty()
                ? "Some of the information is not valid."
                : errors.getFirst().field() + " " + errors.getFirst().message());
    body.setProperty("errors", errors);
    return body;
  }

  private static String withoutMethod(ConstraintViolation<?> violation) {
    String path = violation.getPropertyPath().toString();
    return path.substring(path.indexOf('.') + 1);
  }

  @ExceptionHandler
  ProblemDetail outdated(OptimisticLockingFailureException ex) {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONFLICT, "This item was changed elsewhere. Reload it and try again.");
  }

  /** Left to Spring Security, which answers 401 or 403. */
  @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
  void security(RuntimeException ex) {
    throw ex;
  }

  @ExceptionHandler
  ProblemDetail unexpected(Exception ex) {
    LOG.error("Unexpected failure", ex);
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.");
  }

  private static String message(FieldError error) {
    @Nullable String message = error.getDefaultMessage();
    return message == null ? "is not valid" : message;
  }

  private static String snakeCase(String field) {
    return field.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
  }
}
