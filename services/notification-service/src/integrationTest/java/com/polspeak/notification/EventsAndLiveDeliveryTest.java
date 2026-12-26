package com.polspeak.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.awaitility.Awaitility.await;

import com.polspeak.common.events.EventEnvelope;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** From an event in Kafka to the database and to an open WebSocket. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "spring.datasource.password=replaced-by-the-container",
      "polspeak.events.send-interval=50ms",
      "polspeak.events.retries=2",
      "polspeak.events.first-pause=50ms"
    })
@Import({Containers.class, EventsAndLiveDeliveryTest.Doubles.class})
class EventsAndLiveDeliveryTest {

  private static final String TOPIC = "polspeak.user-events";
  private static final String ORIGIN = "http://localhost:3000";
  private static final Duration SOON = Duration.ofSeconds(30);
  private static final int PARTITIONS_OF_ALL_TOPICS = 15;

  @TestConfiguration(proxyBeanMethods = false)
  static class Doubles {

    @Bean
    @ServiceConnection
    KafkaContainer kafka() {
      return new KafkaContainer("apache/kafka:4.4.0")
          .withStartupAttempts(3) // its start script sometimes cannot run at the first attempt
          .withEnv("KAFKA_HEAP_OPTS", "-Xms256m -Xmx256m");
    }

    /** A token reads "ROLE.user-id". */
    @Bean
    JwtDecoder jwtDecoder() {
      return token -> {
        int dot = token.indexOf('.');
        return Jwt.withTokenValue(token)
            .header("alg", "none")
            .subject(token.substring(dot + 1))
            .claim("role", token.substring(0, dot))
            .issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(600))
            .build();
      };
    }
  }

  @Autowired private KafkaTemplate<String, String> kafka;
  @Autowired private ConsumerFactory<String, String> consumers;
  @Autowired private JdbcClient db;
  @Autowired private JsonMapper json;

  @Autowired
  @Qualifier("broadcastListener")
  private ConcurrentMessageListenerContainer<String, String> broadcasts;

  @LocalServerPort private int port;

  @Test
  void anEventSentTwiceIsStoredOnce() {
    UUID user = UUID.randomUUID();
    UUID marker = UUID.randomUUID();
    String event = registered(user);

    send(user, event);
    send(user, event);
    send(user, registered(marker)); // same key, so it is read after both

    await().atMost(SOON).until(() -> stored(marker) == 1);
    assertThat(stored(user)).isEqualTo(1);
  }

  @Test
  void aBrokenEventEndsInTheDeadLetterTopic() {
    UUID key = UUID.randomUUID();
    String broken = envelope(Map.of("user_id", "not-an-id", "role", "TEACHER"));

    send(key, broken);

    assertThat(deadLetter(key)).isEqualTo(broken);
  }

  @Test
  void aNewNotificationIsPushedToTheOpenConnection() throws InterruptedException {
    UUID user = UUID.randomUUID();
    var frames = new LinkedBlockingQueue<String>();
    await()
        .atMost(SOON)
        .until(() -> {
          var assigned = broadcasts.getAssignedPartitions();
          return assigned != null && assigned.size() == PARTITIONS_OF_ALL_TOPICS;
        });

    try (HttpClient client = HttpClient.newHttpClient()) {
      WebSocket socket = connect(client, "TEACHER." + user, ORIGIN, frames);
      send(user, registered(user));

      String frame = frames.poll(SOON.toSeconds(), TimeUnit.SECONDS);
      assertThat(frame).isNotNull();
      JsonNode pushed = json.readTree(frame);
      assertThat(pushed.get("kind").asString()).isEqualTo("notification");
      assertThat(pushed.get("body").get("type").asString()).isEqualTo("USER_REGISTERED");
      socket.abort();
    }
  }

  @Test
  void aConnectionWithoutATokenIsRefused() {
    assertThat(refusal(null, ORIGIN)).isEqualTo(401);
  }

  @Test
  void aConnectionFromAForeignPageIsRefused() {
    assertThat(refusal("TEACHER." + UUID.randomUUID(), "https://foreign.example.org"))
        .isEqualTo(403);
  }

  private int refusal(@Nullable String token, String origin) {
    try (HttpClient client = HttpClient.newHttpClient()) {
      Throwable failure =
          catchThrowable(() -> connect(client, token, origin, new LinkedBlockingQueue<>()));
      assertThat(failure).hasCauseInstanceOf(WebSocketHandshakeException.class);
      return ((WebSocketHandshakeException) failure.getCause()).getResponse().statusCode();
    }
  }

  private WebSocket connect(
      HttpClient client, @Nullable String token, String origin, BlockingQueue<String> frames) {
    var builder = client.newWebSocketBuilder().header("Origin", origin);
    if (token != null) {
      builder.header("Authorization", "Bearer " + token);
    }
    var listener =
        new WebSocket.Listener() {
          private final StringBuilder text = new StringBuilder();

          @Override
          public @Nullable CompletionStage<?> onText(
              WebSocket socket, CharSequence data, boolean last) {
            text.append(data);
            if (last) {
              frames.add(text.toString());
              text.setLength(0);
            }
            socket.request(1);
            return null;
          }
        };
    return builder.buildAsync(URI.create("ws://localhost:" + port + "/ws"), listener).join();
  }

  private void send(UUID key, String event) {
    kafka.send(TOPIC, key.toString(), event).join();
  }

  private String registered(UUID user) {
    return envelope(Map.of("user_id", user, "display_name", "Invented", "role", "TEACHER"));
  }

  private String envelope(Map<String, ?> payload) {
    return json.writeValueAsString(
        new EventEnvelope<>(
            UUID.randomUUID(), "user.registered", 1, Instant.now(), "test", null, payload));
  }

  private long stored(UUID user) {
    return db.sql("SELECT count(*) FROM notifications WHERE user_id = ?")
        .param(user)
        .query(Long.class)
        .single();
  }

  private String deadLetter(UUID key) {
    var found = new ArrayList<String>();
    try (Consumer<String, String> consumer =
        consumers.createConsumer("reader-" + UUID.randomUUID(), null)) {
      consumer.subscribe(List.of(TOPIC + ".DLT"));
      await()
          .atMost(SOON)
          .until(() -> {
            for (ConsumerRecord<String, String> message : consumer.poll(Duration.ofMillis(500))) {
              if (key.toString().equals(message.key())) {
                found.add(message.value());
              }
            }
            return !found.isEmpty();
          });
    }
    return found.getFirst();
  }
}
