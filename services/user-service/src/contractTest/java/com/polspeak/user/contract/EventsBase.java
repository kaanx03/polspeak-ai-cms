package com.polspeak.user.contract;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventPublisher;
import com.polspeak.user.UserServiceApplication;
import com.polspeak.user.account.UserService;
import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import sh.stubborn.contract.verifier.converter.YamlContract;
import sh.stubborn.contract.verifier.messaging.MessageVerifierReceiver;
import sh.stubborn.contract.verifier.messaging.MessageVerifierSender;
import sh.stubborn.contract.verifier.messaging.internal.ContractVerifierMessage;
import sh.stubborn.contract.verifier.messaging.internal.ContractVerifierMessaging;
import sh.stubborn.contract.verifier.messaging.internal.ContractVerifierObjectMapper;
import sh.stubborn.contract.verifier.messaging.noop.NoOpStubMessages;
import tools.jackson.databind.json.JsonMapper;

/** Causes the events in contracts/events and hands them to the generated tests, without Kafka. */
@SpringBootTest(classes = EventsBase.Messages.class)
@ActiveProfiles("lab")
public abstract class EventsBase {

  @Autowired private UserService users;

  protected void registerTeacher() {
    users.register(UUID.randomUUID() + "@example.org", "correct horse battery", "Test", null);
  }

  @TestConfiguration(proxyBeanMethods = false)
  @Import(UserServiceApplication.class)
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
              UUID.randomUUID(), type, 1, clock.instant(), "user-service", ownerId, payload);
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
