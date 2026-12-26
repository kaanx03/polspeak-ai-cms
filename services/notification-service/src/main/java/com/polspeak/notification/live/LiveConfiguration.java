package com.polspeak.notification.live;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration(proxyBeanMethods = false)
@EnableWebSocket
class LiveConfiguration implements WebSocketConfigurer {

  private final LiveSocketHandler handler;
  private final LiveHandshake handshake;

  LiveConfiguration(LiveSocketHandler handler, LiveHandshake handshake) {
    this.handler = handler;
    this.handshake = handshake;
  }

  @Override
  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    // LiveHandshake checks the origin, and more strictly than the built-in check.
    registry.addHandler(handler, "/ws").addInterceptors(handshake).setAllowedOrigins("*");
  }
}
