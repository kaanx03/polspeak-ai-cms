package com.polspeak.gateway;

import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** Gives every request an id that appears in the logs of all services it passes. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class RequestIdFilter implements WebFilter {

  static final String HEADER = "X-Request-Id";

  private static final Pattern VALID = Pattern.compile("[A-Za-z0-9-]{8,64}");

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    String received = exchange.getRequest().getHeaders().getFirst(HEADER);
    String id =
        received != null && VALID.matcher(received).matches()
            ? received
            : UUID.randomUUID().toString();
    var headers = exchange.getResponse().getHeaders();
    headers.set(HEADER, id);
    // The service repeats the header; it must not appear twice.
    exchange
        .getResponse()
        .beforeCommit(() -> {
          headers.set(HEADER, id);
          return Mono.empty();
        });
    return chain.filter(exchange.mutate().request(r -> r.headers(h -> h.set(HEADER, id))).build());
  }
}
