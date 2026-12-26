package com.polspeak.notification.contract;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.notification.ApiTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import sh.stubborn.contract.stubrunner.StubTrigger;
import sh.stubborn.contract.stubrunner.StubsMode;
import sh.stubborn.contract.stubrunner.spring.AutoConfigureStubRunner;
import sh.stubborn.contract.verifier.converter.YamlContract;
import sh.stubborn.contract.verifier.messaging.MessageVerifierSender;
import sh.stubborn.contract.verifier.messaging.internal.ContractVerifierMessage;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Handles the events of other services exactly as their published contracts describe them. */
@AutoConfigureStubRunner(
    ids = {"com.polspeak:user-service", "com.polspeak:classroom-service"},
    stubsMode = StubsMode.LOCAL)
class EventContractsTest extends ApiTest {

  /** The user of the example. */
  private static final UUID USER = UUID.fromString("0d9c7f5e-6a1b-4f5c-8a55-3f2b1c9d8e70");

  @Autowired private StubTrigger stubs;

  @Test
  void aRegisteredUserIsWelcomed() {
    assertThat(stubs.trigger("user_registered")).isTrue();

    JsonNode page = read(get("/api/v1/notifications", Caller.teacher(USER)));

    assertThat(page.get("unread_count").asInt()).isEqualTo(1);
    assertThat(page.get("items").get(0).get("type").asString()).isEqualTo("USER_REGISTERED");
  }

  @Test
  void homeworkIsAnnouncedUntilTheStudentIsDeleted() {
    var student = Caller.student(USER);
    assertThat(stubs.trigger("homework_assigned")).isTrue();

    JsonNode page = read(get("/api/v1/notifications", student));
    assertThat(page.get("items").get(0).get("type").asString()).isEqualTo("HOMEWORK_ASSIGNED");

    assertThat(stubs.trigger("learner_deleted")).isTrue();
    assertThat(read(get("/api/v1/notifications", student)).get("items")).isEmpty();
  }

  /** Hands the example of a contract to the handlers, as the receiver does with a real event. */
  @TestConfiguration(proxyBeanMethods = false)
  static class Delivery {

    @Bean
    MessageVerifierSender<ContractVerifierMessage> delivery(
        List<EventHandler> handlers, JsonMapper json) {
      return new MessageVerifierSender<>() {
        @Override
        public void send(ContractVerifierMessage message, String topic, YamlContract contract) {
          send(message.getPayload(), message.getHeaders(), topic, contract);
        }

        @Override
        public <T> void send(
            T payload, Map<String, Object> headers, String topic, YamlContract contract) {
          String text = payload instanceof String s ? s : json.writeValueAsString(payload);
          EventEnvelope<JsonNode> event = json.readValue(text, new TypeReference<>() {});
          handlers.stream()
              .filter(handler -> handler.types().contains(event.type()))
              .forEach(handler -> handler.handle(event));
        }
      };
    }
  }
}
