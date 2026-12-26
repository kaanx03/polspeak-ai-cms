package com.polspeak.notification.live;

import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PongMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/** The browser only listens. What it sends is kept small and ignored. */
@Component
class LiveSocketHandler extends TextWebSocketHandler {

  static final String USER = "userId";
  static final String EXPIRES = "expiresAt";

  private static final int FRAME_BYTES = 1_024;

  private final LiveConnections connections;

  LiveSocketHandler(LiveConnections connections) {
    this.connections = connections;
  }

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    session.setTextMessageSizeLimit(FRAME_BYTES);
    session.setBinaryMessageSizeLimit(FRAME_BYTES);
    connections.add(userOf(session), session, (Instant) session.getAttributes().get(EXPIRES));
  }

  @Override
  protected void handleTextMessage(WebSocketSession session, TextMessage message) {
    connections.seen(userOf(session), session.getId());
  }

  @Override
  protected void handlePongMessage(WebSocketSession session, PongMessage message) {
    connections.seen(userOf(session), session.getId());
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    connections.remove(userOf(session), session.getId());
  }

  private static UUID userOf(WebSocketSession session) {
    return (UUID) session.getAttributes().get(USER);
  }
}
