package com.polspeak.common.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.IntStream;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(
    properties = {
      "spring.application.name=test-service",
      "spring.flyway.locations=classpath:db/events",
      "spring.kafka.consumer.auto-offset-reset=earliest",
      "polspeak.events.topic=" + EventDeliveryTest.TOPIC,
      "polspeak.events.listen-to=" + EventDeliveryTest.TOPIC,
      "polspeak.events.send-interval=50ms",
      "polspeak.events.retries=2",
      "polspeak.events.first-pause=50ms"
    })
class EventDeliveryTest {

  static final String TOPIC = "test.events";

  private static final Duration SOON = Duration.ofSeconds(20);

  @Autowired private EventPublisher events;
  @Autowired private TransactionTemplate transaction;
  @Autowired private KafkaTemplate<String, String> kafka;
  @Autowired private ConsumerFactory<String, String> consumers;
  @Autowired private KafkaContainer broker;
  @Autowired private JdbcClient db;
  @Autowired private JsonMapper json;
  @Autowired private Recorder recorder;
  @Autowired private Broadcast broadcast;

  private final UUID key = UUID.randomUUID();

  @BeforeEach
  void forget() {
    recorder.clear();
  }

  @Test
  void anEventIsSentWithItsChange() {
    transaction.executeWithoutResult(_ -> events.publish("test.ok", key, key, Map.of("n", 1)));

    await().atMost(SOON).untilAsserted(() -> assertThat(recorder.numbers(key)).containsExactly(1));
    await().atMost(SOON).untilAsserted(() -> assertThat(broadcast.numbers(key)).contains(1));
    EventEnvelope<JsonNode> event = recorder.of(key).getFirst();
    assertThat(event.producer()).isEqualTo("test-service");
    assertThat(event.version()).isEqualTo(1);
  }

  @Test
  void aChangeThatIsRolledBackSendsNothing() {
    transaction.executeWithoutResult(status -> {
      events.publish("test.ok", key, key, Map.of("n", 1));
      status.setRollbackOnly();
    });
    transaction.executeWithoutResult(_ -> events.publish("test.ok", key, key, Map.of("n", 2)));

    await().atMost(SOON).untilAsserted(() -> assertThat(recorder.numbers(key)).containsExactly(2));
  }

  @Test
  void publishingNeedsATransaction() {
    assertThatIllegalStateException()
        .isThrownBy(() -> events.publish("test.ok", key, key, Map.of()));
  }

  @Test
  void eventsWithOneKeyKeepTheirOrder() {
    List<Integer> numbers = IntStream.range(0, 250).boxed().toList();
    transaction.executeWithoutResult(
        _ -> numbers.forEach(n -> events.publish("test.ok", key, key, Map.of("n", n))));

    await().atMost(SOON).untilAsserted(() -> assertThat(recorder.numbers(key)).isEqualTo(numbers));
  }

  @Test
  void aRepeatedEventHasNoSecondEffect() {
    String text = envelope("test.ok", 1);
    send(text);
    send(text);
    send(envelope("test.ok", 2));

    await().atMost(SOON).until(() -> recorder.numbers(key).contains(2));
    assertThat(recorder.numbers(key)).containsExactly(1, 2);
  }

  @Test
  void aFailingEventIsRepeatedAndThenPutAside() {
    send(envelope("test.broken", 1));
    send(envelope("test.ok", 2));

    await().atMost(SOON).until(() -> recorder.numbers(key).contains(2));
    assertThat(recorder.numbers(key)).containsExactly(1, 1, 1, 2);
    assertThat(deadLetters()).hasSize(1).first().asString().contains("test.broken");
  }

  @Test
  void anUnreadableEventIsPutAsideAtOnce() {
    send("not an event");
    send("{}");
    send(envelope("test.ok", 3));

    await().atMost(SOON).until(() -> recorder.numbers(key).contains(3));
    assertThat(deadLetters()).containsExactly("not an event", "{}");
  }

  @Test
  void eventsWaitWhileKafkaIsDown() {
    var docker = broker.getDockerClient();
    docker.pauseContainerCmd(broker.getContainerId()).exec();
    try {
      transaction.executeWithoutResult(_ -> events.publish("test.ok", key, key, Map.of("n", 1)));
      await()
          .during(Duration.ofSeconds(2))
          .atMost(Duration.ofSeconds(4))
          .until(() -> recorder.of(key).isEmpty() && waiting() == 1);
    } finally {
      docker.unpauseContainerCmd(broker.getContainerId()).exec();
    }
    await()
        .atMost(Duration.ofSeconds(40))
        .untilAsserted(() -> assertThat(recorder.numbers(key)).containsExactly(1));
    await().atMost(SOON).until(() -> waiting() == 0);
  }

  private void send(String text) {
    kafka.send(TOPIC, key.toString(), text).join();
  }

  private long waiting() {
    return db.sql("SELECT count(*) FROM outbox_events").query(Long.class).single();
  }

  private String envelope(String type, int number) {
    return json.writeValueAsString(
        new EventEnvelope<>(
            UUID.randomUUID(), type, 1, Instant.now(), "test", key, Map.of("n", number)));
  }

  private List<String> deadLetters() {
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
    return found;
  }

  /** Remembers events by owner. */
  private static class Memory {

    private final Collection<EventEnvelope<JsonNode>> events = new ConcurrentLinkedQueue<>();

    void add(EventEnvelope<JsonNode> event) {
      events.add(event);
    }

    void clear() {
      events.clear();
    }

    List<EventEnvelope<JsonNode>> of(UUID owner) {
      return events.stream().filter(e -> owner.equals(e.ownerId())).toList();
    }

    List<Integer> numbers(UUID owner) {
      return of(owner).stream().map(e -> e.payload().get("n").asInt()).toList();
    }
  }

  static class Recorder extends Memory implements EventHandler {

    @Override
    public Set<String> types() {
      return Set.of("test.ok", "test.broken");
    }

    @Override
    public void handle(EventEnvelope<JsonNode> event) {
      add(event);
      if (event.type().equals("test.broken")) {
        throw new IllegalStateException("This event always fails");
      }
    }
  }

  static class Broadcast extends Memory implements BroadcastEventHandler {

    @Override
    public Set<String> types() {
      return Set.of("test.ok");
    }

    @Override
    public void handle(EventEnvelope<JsonNode> event) {
      add(event);
    }
  }

  @Configuration
  @EnableAutoConfiguration
  static class Application {

    @Bean
    Recorder recorder() {
      return new Recorder();
    }

    @Bean
    Broadcast broadcast() {
      return new Broadcast();
    }
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Containers {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
      return new PostgreSQLContainer("postgres:18.7-alpine");
    }

    @Bean
    @ServiceConnection
    KafkaContainer kafka() {
      return new KafkaContainer("apache/kafka:4.4.0")
          .withStartupAttempts(3) // its start script sometimes cannot run at the first attempt
          .withEnv("KAFKA_HEAP_OPTS", "-Xms256m -Xmx256m");
    }
  }
}
