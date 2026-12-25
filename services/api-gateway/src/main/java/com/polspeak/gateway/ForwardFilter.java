package com.polspeak.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Passes the checked token on as a bearer token. Services never see the cookie or an unchecked
 * header.
 */
@Component
class ForwardFilter implements GlobalFilter, Ordered {

  @Override
  public int getOrder() {
    return Ordered.HIGHEST_PRECEDENCE + 1;
  }

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    return exchange
        .getPrincipal()
        .ofType(JwtAuthenticationToken.class)
        .map(user -> user.getToken().getTokenValue())
        .defaultIfEmpty("")
        .flatMap(token -> chain.filter(exchange.mutate().request(r -> replace(r, token)).build()));
  }

  private static void replace(ServerHttpRequest.Builder request, String token) {
    request.headers(headers -> {
      headers.remove(HttpHeaders.COOKIE);
      headers.remove(HttpHeaders.AUTHORIZATION);
      if (!token.isEmpty()) {
        headers.setBearerAuth(token);
      }
    });
  }
}
