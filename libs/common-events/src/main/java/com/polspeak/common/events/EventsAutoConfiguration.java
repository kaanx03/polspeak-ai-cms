package com.polspeak.common.events;

import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.JdbcClientAutoConfiguration;
import org.springframework.boot.kafka.autoconfigure.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.boot.transaction.autoconfigure.TransactionAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.MessageListener;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@AutoConfiguration(
    after = {
      KafkaAutoConfiguration.class,
      JdbcClientAutoConfiguration.class,
      TransactionAutoConfiguration.class
    })
@EnableConfigurationProperties(EventsProperties.class)
public class EventsAutoConfiguration {

  private static final String DEAD_LETTERS = ".DLT";
  private static final int PARTITIONS = 3;

  @Bean
  @ConditionalOnProperty(name = "polspeak.events.enabled", havingValue = "false")
  EventPublisher loggingEventPublisher() {
    return new LoggingEventPublisher();
  }

  @Configuration(proxyBeanMethods = false)
  @EnableScheduling
  @ConditionalOnProperty(name = "polspeak.events.enabled", matchIfMissing = true)
  static class WithKafka {

    @Bean
    @ConditionalOnProperty("polspeak.events.topic")
    Outbox outbox(
        JdbcClient db,
        TransactionTemplate transaction,
        KafkaTemplate<String, String> kafka,
        JsonMapper json,
        ObjectProvider<Clock> clock,
        EventsProperties properties,
        @Value("${spring.application.name}") String service,
        ObjectProvider<Tracer> tracer,
        ObjectProvider<Propagator> propagator) {
      return new Outbox(
          db,
          transaction,
          kafka,
          json,
          clock.getIfAvailable(Clock::systemUTC),
          service,
          properties.topic(),
          new EventTrace(
              tracer.getIfAvailable(() -> Tracer.NOOP),
              propagator.getIfAvailable(() -> Propagator.NOOP)));
    }

    /** While Kafka is down, sending gives up quickly, and the event stays in the outbox. */
    @Bean
    DefaultKafkaProducerFactoryCustomizer shortSendTimeouts() {
      return producers ->
          producers.updateConfigs(
              Map.of(
                  ProducerConfig.MAX_BLOCK_MS_CONFIG, 5_000,
                  ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 5_000,
                  ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 10_000));
    }

    /** Creates the topics of this service, and the ones it reads in case it starts first. */
    @Bean
    KafkaAdmin.NewTopics eventTopics(EventsProperties properties) {
      var names = new TreeSet<>(properties.listenTo());
      if (properties.topic() != null) {
        names.add(properties.topic());
      }
      return new KafkaAdmin.NewTopics(
          names.stream()
              .flatMap(name -> Stream.of(name, name + DEAD_LETTERS))
              .map(name -> TopicBuilder.name(name).partitions(PARTITIONS).replicas(1).build())
              .toArray(NewTopic[]::new));
    }

    @Bean
    @ConditionalOnBean(EventHandler.class)
    EventReceiver eventReceiver(
        List<EventHandler> handlers,
        JdbcClient db,
        TransactionTemplate transaction,
        JsonMapper json,
        ObjectProvider<Clock> clock) {
      return new EventReceiver(
          handlers, db, transaction, json, clock.getIfAvailable(Clock::systemUTC));
    }

    @Bean
    @ConditionalOnBean(EventHandler.class)
    ConcurrentMessageListenerContainer<String, String> eventListener(
        EventReceiver receiver,
        ConsumerFactory<String, String> consumers,
        KafkaTemplate<String, String> kafka,
        EventsProperties properties,
        @Value("${spring.application.name}") String service,
        @Value("${polspeak.events.workers:1}") int workers) {
      var container =
          container(consumers, properties, service, message -> receiver.receive(message));
      container.setConcurrency(workers);
      var deadLetters =
          new DeadLetterPublishingRecoverer(
              kafka,
              (failed, _) -> new TopicPartition(failed.topic() + DEAD_LETTERS, failed.partition()));
      var pauses = new ExponentialBackOffWithMaxRetries(properties.retries());
      pauses.setInitialInterval(properties.firstPause().toMillis());
      pauses.setMultiplier(2);
      var errors = new DefaultErrorHandler(deadLetters, pauses);
      errors.addNotRetryableExceptions(MalformedEventException.class, JacksonException.class);
      container.setCommonErrorHandler(errors);
      return container;
    }

    @Bean
    @ConditionalOnBean(BroadcastEventHandler.class)
    ConcurrentMessageListenerContainer<String, String> broadcastListener(
        List<BroadcastEventHandler> handlers,
        JsonMapper json,
        ConsumerFactory<String, String> consumers,
        EventsProperties properties,
        @Value("${spring.application.name}") String service) {
      var container =
          container(
              consumers,
              properties,
              service + "-copy-" + UUID.randomUUID(),
              message -> {
                var event = EventReceiver.read(json, message);
                handlers.stream()
                    .filter(h -> h.types().contains(event.type()))
                    .forEach(h -> h.handle(event));
              });
      var settings = new Properties();
      settings.putAll(Map.of(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest"));
      container.getContainerProperties().setKafkaConsumerProperties(settings);
      return container;
    }

    private static ConcurrentMessageListenerContainer<String, String> container(
        ConsumerFactory<String, String> consumers,
        EventsProperties properties,
        String group,
        Consumer<String> action) {
      var settings = new ContainerProperties(properties.listenTo().toArray(String[]::new));
      settings.setGroupId(group);
      settings.setAckMode(ContainerProperties.AckMode.RECORD);
      settings.setObservationEnabled(true); // continues the trace that came with the event
      settings.setMessageListener(
          (MessageListener<String, String>) message -> action.accept(message.value()));
      return new ConcurrentMessageListenerContainer<>(consumers, settings);
    }
  }
}
