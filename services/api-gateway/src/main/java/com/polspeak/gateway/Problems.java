package com.polspeak.gateway;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import tools.jackson.databind.json.JsonMapper;

/** Answers every failure with problem details, before Spring Boot's own error page. */
@Component
@Order(-2)
class Problems implements ErrorWebExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(Problems.class);

  private final JsonMapper json;

  Problems(JsonMapper json) {
    this.json = json;
  }

  @Override
  public Mono<Void> handle(ServerWebExchange exchange, Throwable failure) {
    if (exchange.getResponse().isCommitted()) {
      return Mono.error(failure);
    }
    String path = exchange.getRequest().getPath().value();
    if (failure instanceof NotFoundException
        || failure instanceof ConnectException
        || failure instanceof UnknownHostException) {
      LOG.warn("No service answers {}: {}", path, failure.getMessage());
      return write(
          exchange,
          HttpStatus.SERVICE_UNAVAILABLE,
          "This part of PolSpeak is not available right now. Please try again in a moment.");
    }
    if (failure instanceof TimeoutException || status(failure) == HttpStatus.GATEWAY_TIMEOUT) {
      LOG.warn("A service took too long to answer {}", path);
      return write(
          exchange, HttpStatus.GATEWAY_TIMEOUT, "The answer took too long. Please try again.");
    }
    HttpStatusCode status = status(failure);
    if (status.is5xxServerError()) {
      LOG.error("Unexpected failure for {}", path, failure);
      return write(exchange, status, "Something went wrong. Please try again.");
    }
    return write(
        exchange,
        status,
        status == HttpStatus.NOT_FOUND
            ? "This address does not exist."
            : "The request could not be read.");
  }

  Mono<Void> write(ServerWebExchange exchange, HttpStatusCode status, String detail) {
    var response = exchange.getResponse();
    response.setStatusCode(status);
    response.getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
    byte[] body = json.writeValueAsBytes(ProblemDetail.forStatusAndDetail(status, detail));
    return response.writeWith(Mono.fromSupplier(() -> response.bufferFactory().wrap(body)));
  }

  private static HttpStatusCode status(Throwable failure) {
    return failure instanceof ResponseStatusException e
        ? e.getStatusCode()
        : HttpStatus.INTERNAL_SERVER_ERROR;
  }
}
