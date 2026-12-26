package com.polspeak.notification.live;

import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;

/** The WebSocket connections of this copy of the service. */
@Component
class LiveConnections {

  static final int PER_USER = 5;

  private static final Logger LOG = LoggerFactory.getLogger(LiveConnections.class);
  private static final int SEND_TIME_LIMIT_MILLIS = 5_000;
  private static final int SEND_BUFFER_BYTES = 64 * 1024;
  private static final CloseStatus EXPIRED =
      CloseStatus.POLICY_VIOLATION.withReason("The session has expired");

  /** One open connection. */
  private static final class Connection {

    private final UUID userId;
    private final WebSocketSession session;
    private final Instant expiresAt;
    private volatile Instant lastSeen;

    Connection(UUID userId, WebSocketSession session, Instant expiresAt, Instant now) {
      this.userId = userId;
      this.session = session;
      this.expiresAt = expiresAt;
      this.lastSeen = now;
    }
  }

  private final ConcurrentMap<UUID, List<Connection>> open = new ConcurrentHashMap<>();
  // One thread per send, so that a slow connection holds up nobody else.
  private final ExecutorService senders = Executors.newVirtualThreadPerTaskExecutor();
  private final Clock clock;
  private final Duration silenceLimit;

  LiveConnections(Clock clock, @Value("${polspeak.live.ping-interval}") Duration pingInterval) {
    this.clock = clock;
    this.silenceLimit = pingInterval.multipliedBy(3);
  }

  /** The oldest connection of a user makes room if there are too many. */
  void add(UUID userId, WebSocketSession session, Instant expiresAt) {
    var safe =
        new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MILLIS, SEND_BUFFER_BYTES);
    var added = new Connection(userId, safe, expiresAt, clock.instant());
    var tooMany = new ArrayList<Connection>();
    open.compute(
        userId,
        (_, current) -> {
          var next = new ArrayList<Connection>(current == null ? List.of() : current);
          next.add(added);
          while (next.size() > PER_USER) {
            tooMany.add(next.removeFirst());
          }
          return List.copyOf(next);
        });
    tooMany.forEach(c -> close(c, CloseStatus.POLICY_VIOLATION.withReason("Too many windows")));
  }

  void remove(UUID userId, String sessionId) {
    open.computeIfPresent(
        userId,
        (_, current) -> {
          var next = current.stream().filter(c -> !c.session.getId().equals(sessionId)).toList();
          return next.isEmpty() ? null : next;
        });
  }

  void seen(UUID userId, String sessionId) {
    open.getOrDefault(userId, List.of()).stream()
        .filter(c -> c.session.getId().equals(sessionId))
        .forEach(c -> c.lastSeen = clock.instant());
  }

  void send(UUID userId, String text) {
    var message = new TextMessage(text);
    for (Connection connection : open.getOrDefault(userId, List.of())) {
      if (isExpired(connection)) {
        drop(connection, EXPIRED);
      } else {
        deliver(connection, message);
      }
    }
  }

  @Scheduled(fixedDelayString = "${polspeak.live.ping-interval}")
  void ping() {
    Instant tooOld = clock.instant().minus(silenceLimit);
    for (Connection connection : all()) {
      if (connection.lastSeen.isBefore(tooOld)) {
        drop(connection, CloseStatus.SESSION_NOT_RELIABLE);
      } else {
        deliver(connection, new PingMessage());
      }
    }
  }

  @Scheduled(fixedDelayString = "5s")
  void closeExpired() {
    all().stream().filter(this::isExpired).forEach(c -> drop(c, EXPIRED));
  }

  @PreDestroy
  void stop() {
    all().forEach(c -> drop(c, CloseStatus.SERVICE_RESTARTED));
    senders.close();
  }

  private List<Connection> all() {
    return open.values().stream().flatMap(List::stream).toList();
  }

  private boolean isExpired(Connection connection) {
    return !clock.instant().isBefore(connection.expiresAt);
  }

  private void deliver(Connection connection, WebSocketMessage<?> message) {
    senders.execute(() -> {
      try {
        connection.session.sendMessage(message);
      } catch (IOException | RuntimeException e) {
        LOG.debug("A connection could not be written to", e);
        drop(connection, CloseStatus.SESSION_NOT_RELIABLE);
      }
    });
  }

  private void drop(Connection connection, CloseStatus status) {
    remove(connection.userId, connection.session.getId());
    close(connection, status);
  }

  private void close(Connection connection, CloseStatus status) {
    if (senders.isShutdown()) {
      return;
    }
    senders.execute(() -> {
      try {
        connection.session.close(status);
      } catch (IOException e) {
        LOG.debug("A connection could not be closed", e);
      }
    });
  }
}
