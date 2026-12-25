package com.polspeak.gateway;

import java.net.InetSocketAddress;
import java.security.Principal;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.filter.ratelimit.RedisRateLimiter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/** One token bucket per user, or per address without a session. Without Redis nobody is refused. */
@Component
class RequestLimitFilter implements GlobalFilter, Ordered {

  private final RedisRateLimiter buckets;
  private final Problems problems;

  RequestLimitFilter(RedisRateLimiter buckets, Problems problems) {
    this.buckets = buckets;
    this.problems = problems;
  }

  @Override
  public int getOrder() {
    return Ordered.HIGHEST_PRECEDENCE;
  }

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    if (!exchange.getRequest().getPath().value().startsWith("/api/")) {
      return chain.filter(exchange);
    }
    return exchange
        .getPrincipal()
        .map(Principal::getName)
        .defaultIfEmpty("address-" + address(exchange))
        .flatMap(caller -> buckets.isAllowed("api", caller))
        .flatMap(answer -> {
          if (answer.isAllowed()) {
            return chain.filter(exchange);
          }
          exchange.getResponse().getHeaders().set(HttpHeaders.RETRY_AFTER, "1");
          return problems.write(
              exchange,
              HttpStatus.TOO_MANY_REQUESTS,
              "Too many requests. Please wait a moment and try again.");
        });
  }

  static String address(ServerWebExchange exchange) {
    InetSocketAddress remote = exchange.getRequest().getRemoteAddress();
    return remote == null || remote.getAddress() == null
        ? "unknown"
        : remote.getAddress().getHostAddress();
  }

  @Configuration
  static class Buckets {

    @Bean
    RedisRateLimiter redisRateLimiter(GatewayProperties properties) {
      var limit = properties.requestLimit();
      return new RedisRateLimiter(limit.perSecond(), limit.burst(), 1);
    }
  }
}
