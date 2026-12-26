package com.polspeak.notification.live;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

class LiveConnectionsTest {

  private static final Instant NOW = Instant.parse("2027-01-04T12:00:00Z");

  private final LiveConnections connections =
      new LiveConnections(Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofSeconds(25));
  private final UUID user = UUID.randomUUID();

  @AfterEach
  void stop() {
    connections.stop();
  }

  @Test
  void aPushReachesEveryConnectionOfTheUserAndNoOther() throws IOException {
    WebSocketSession first = open(user, NOW.plusSeconds(60));
    WebSocketSession second = open(user, NOW.plusSeconds(60));
    WebSocketSession stranger = open(UUID.randomUUID(), NOW.plusSeconds(60));

    connections.send(user, "news");

    verify(first, timeout(2000)).sendMessage(new TextMessage("news"));
    verify(second, timeout(2000)).sendMessage(new TextMessage("news"));
    verify(stranger, after(100).never()).sendMessage(any());
  }

  @Test
  void anExpiredConnectionIsClosedAndGetsNothing() throws IOException {
    WebSocketSession expired = open(user, NOW);

    connections.send(user, "news");

    verify(expired, timeout(2000)).close(any(CloseStatus.class));
    verify(expired, never()).sendMessage(any());
  }

  @Test
  void theOldestConnectionMakesRoom() throws IOException {
    WebSocketSession oldest = open(user, NOW.plusSeconds(60));
    for (int i = 0; i < LiveConnections.PER_USER; i++) {
      open(user, NOW.plusSeconds(60));
    }

    verify(oldest, timeout(2000)).close(any(CloseStatus.class));
  }

  private WebSocketSession open(UUID owner, Instant expiresAt) {
    WebSocketSession session = mock(WebSocketSession.class);
    when(session.getId()).thenReturn(UUID.randomUUID().toString());
    when(session.isOpen()).thenReturn(true);
    connections.add(owner, session, expiresAt);
    return session;
  }
}
