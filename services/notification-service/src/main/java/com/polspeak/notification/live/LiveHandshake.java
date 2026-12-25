package com.polspeak.notification.live;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

/**
 * Lets a connection open only for a signed-in user on an allowed page. A browser adds the session
 * cookie to a WebSocket of any site, so the origin has to be checked.
 */
@Component
class LiveHandshake implements HandshakeInterceptor {

  private final List<String> allowedOrigins;

  LiveHandshake(@Value("${polspeak.allowed-origins}") List<String> allowedOrigins) {
    this.allowedOrigins = List.copyOf(allowedOrigins);
  }

  @Override
  public boolean beforeHandshake(
      ServerHttpRequest request,
      ServerHttpResponse response,
      WebSocketHandler handler,
      Map<String, Object> attributes) {
    String origin = request.getHeaders().getOrigin();
    if (origin == null || !allowedOrigins.contains(origin)) {
      response.setStatusCode(HttpStatus.FORBIDDEN);
      return false;
    }
    if (request.getPrincipal() instanceof JwtAuthenticationToken user) {
      String role = user.getToken().getClaimAsString("role");
      Instant expiresAt = user.getToken().getExpiresAt();
      if (expiresAt != null && !"SERVICE".equals(role)) {
        attributes.put(LiveSocketHandler.USER, UUID.fromString(user.getToken().getSubject()));
        attributes.put(LiveSocketHandler.EXPIRES, expiresAt);
        return true;
      }
    }
    response.setStatusCode(HttpStatus.FORBIDDEN);
    return false;
  }

  @Override
  public void afterHandshake(
      ServerHttpRequest request,
      ServerHttpResponse response,
      WebSocketHandler handler,
      @Nullable Exception exception) {
    // Nothing is left to do.
  }
}
