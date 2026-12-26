package com.polspeak.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Reads which sessions ended before their token expires. Only user-service writes these keys. */
@Component
class EndedSessions {

  private static final Logger LOG = LoggerFactory.getLogger(EndedSessions.class);

  private final ReactiveStringRedisTemplate redis;

  EndedSessions(ReactiveStringRedisTemplate redis) {
    this.redis = redis;
  }

  /** Without Redis, tokens are still verified and expire on their own. */
  Mono<Boolean> contains(Jwt token) {
    Number version = token.getClaim("ver");
    if (version == null || token.getId() == null || token.getSubject() == null) {
      return Mono.just(true);
    }
    Mono<Boolean> ended = redis.hasKey("session:ended:" + token.getId());
    Mono<Boolean> outdated =
        redis
            .opsForValue()
            .get("session:min-version:" + token.getSubject())
            .map(minimum -> version.longValue() < Long.parseLong(minimum))
            .defaultIfEmpty(false);
    return Mono.zip(ended, outdated, (a, b) -> a || b)
        .onErrorResume(e -> {
          LOG.warn("Redis is not available, ended sessions cannot be checked: {}", e.getMessage());
          return Mono.just(false);
        });
  }
}
