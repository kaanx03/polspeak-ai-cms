package com.polspeak.ai.contract;

import com.polspeak.ai.AiServiceApplication;
import com.polspeak.ai.generation.application.CompleteGenerationUseCase;
import com.polspeak.ai.generation.domain.GenerationJob;
import com.polspeak.ai.generation.domain.GenerationJobRepository;
import com.polspeak.ai.generation.domain.GenerationSettings;
import com.polspeak.ai.generation.domain.LessonLength;
import com.polspeak.ai.module.domain.CefrLevel;
import com.polspeak.ai.module.domain.LessonContent;
import com.polspeak.ai.module.domain.ModuleType;
import com.polspeak.ai.module.domain.QuizModule;
import com.polspeak.ai.module.domain.TextModule;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventPublisher;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.testcontainers.postgresql.PostgreSQLContainer;
import sh.stubborn.contract.verifier.converter.YamlContract;
import sh.stubborn.contract.verifier.messaging.MessageVerifierReceiver;
import sh.stubborn.contract.verifier.messaging.MessageVerifierSender;
import sh.stubborn.contract.verifier.messaging.internal.ContractVerifierMessage;
import sh.stubborn.contract.verifier.messaging.internal.ContractVerifierMessaging;
import sh.stubborn.contract.verifier.messaging.internal.ContractVerifierObjectMapper;
import sh.stubborn.contract.verifier.messaging.noop.NoOpStubMessages;
import tools.jackson.databind.json.JsonMapper;

/** Causes the events in contracts/events and hands them to the generated tests, without Kafka. */
@SpringBootTest(
    classes = EventsBase.Messages.class,
    properties = {
      "polspeak.events.enabled=false",
      "ai.generation.poll-interval=1h",
      "polspeak.service-account.secret=unused",
      "eureka.client.enabled=false"
    })
public abstract class EventsBase {

  private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000001");
  private static final UUID TOPIC = UUID.fromString("1c2d3e4f-5a6b-4c7d-8e9f-0a1b2c3d4e5f");

  @ServiceConnection
  static final PostgreSQLContainer DATABASE = new PostgreSQLContainer("postgres:18.7-alpine");

  static {
    DATABASE.start();
  }

  @Autowired private GenerationJobRepository jobs;
  @Autowired private CompleteGenerationUseCase completion;
  @Autowired private Clock clock;

  protected void completeLesson() {
    var settings =
        new GenerationSettings(
            CefrLevel.B1,
            TOPIC,
            LessonLength.SHORT,
            List.of(ModuleType.TEXT, ModuleType.QUIZ),
            null);
    var job = jobs.save(new GenerationJob(UUID.randomUUID(), OWNER, settings, clock.instant()));
    var text = new TextModule("t1", "Anna visited her brother.", null);
    var quiz =
        new QuizModule(
            "q1",
            "Who did Anna visit?",
            List.of(
                new QuizModule.Option("1", "Her brother", true),
                new QuizModule.Option("2", "Her teacher", false)));
    completion.complete(
        job, new LessonContent("Past simple", "A short lesson", List.of(text, quiz)));
  }

  @TestConfiguration(proxyBeanMethods = false)
  @Import(AiServiceApplication.class)
  static class Messages {

    @Bean
    @Primary
    SentEvents sentEvents(JsonMapper json, Clock clock) {
      return new SentEvents(json, clock);
    }

    @Bean
    ContractVerifierMessaging<ContractVerifierMessage> messaging(SentEvents sent) {
      MessageVerifierSender<ContractVerifierMessage> nothing = new NoOpStubMessages<>();
      return new ContractVerifierMessaging<>(nothing, sent) {
        @Override
        protected ContractVerifierMessage convert(ContractVerifierMessage message) {
          return message;
        }
      };
    }

    @Bean
    ContractVerifierObjectMapper contractMapper() {
      return new ContractVerifierObjectMapper();
    }
  }

  /** Puts events into their envelope, as the outbox does. */
  static class SentEvents
      implements EventPublisher, MessageVerifierReceiver<ContractVerifierMessage> {

    private final BlockingQueue<ContractVerifierMessage> sent = new LinkedBlockingQueue<>();
    private final JsonMapper json;
    private final Clock clock;

    SentEvents(JsonMapper json, Clock clock) {
      this.json = json;
      this.clock = clock;
    }

    @Override
    public void publish(String type, UUID key, @Nullable UUID ownerId, Object payload) {
      var event =
          new EventEnvelope<>(
              UUID.randomUUID(), type, 1, clock.instant(), "ai-service", ownerId, payload);
      sent.add(new ContractVerifierMessage(json.writeValueAsString(event), Map.of()));
    }

    @Override
    public ContractVerifierMessage receive(
        String topic, long time, TimeUnit unit, YamlContract contract) {
      return sent.stream().reduce((_, last) -> last).orElse(null);
    }

    @Override
    public ContractVerifierMessage receive(String topic, YamlContract contract) {
      return receive(topic, 0, TimeUnit.SECONDS, contract);
    }
  }
}
