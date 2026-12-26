package com.polspeak.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import com.polspeak.content.media.domain.FileFormat;
import com.polspeak.content.media.domain.MediaFile;
import com.polspeak.content.media.domain.MediaFileRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.transaction.support.TransactionTemplate;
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
    ids = {"com.polspeak:ai-service", "com.polspeak:classroom-service"},
    stubsMode = StubsMode.LOCAL)
class EventContractsTest extends AbstractApiTest {

  /** The teacher of the example. */
  private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000001");

  @Autowired private StubTrigger stubs;
  @Autowired private MediaFileRepository files;

  @Test
  void aGeneratedLessonIsSavedAsADraft() {
    assertThat(stubs.trigger("generation_completed")).isTrue();

    var lessons = body(send(HttpMethod.GET, "/api/v1/lessons", teacher(OWNER), null)).get("items");
    assertThat(lessons.valueStream())
        .filteredOn(lesson -> lesson.get("origin").asString().equals("AI"))
        .singleElement()
        .satisfies(lesson -> {
          assertThat(lesson.get("title").asString()).isEqualTo("Past simple");
          assertThat(lesson.get("status").asString()).isEqualTo("DRAFT");
          // The teacher is the one of the demonstration data, which another test counts.
          String path = "/api/v1/lessons/" + lesson.get("id").asString();
          assertThat(send(HttpMethod.DELETE, path, teacher(OWNER), null)).hasStatus(204);
        });
  }

  @Test
  void theFilesOfDeletedHomeworkAreDeleted() {
    var learner = UUID.fromString("6f1d1c52-6b7e-4a3a-9a55-0c5c8f1a2b11");
    var fileId = UUID.fromString("5d6e7f80-9a1b-4c2d-8e3f-4a5b6c7d8e9f");
    files.save(new MediaFile(fileId, OWNER, learner, "a.pdf", FileFormat.PDF, 1, Instant.EPOCH));

    assertThat(stubs.trigger("homework_deleted")).isTrue();
    assertThat(files.existsById(fileId)).isFalse();
  }

  /** Hands the example of a contract to the handlers, as the receiver does with a real event. */
  @TestConfiguration(proxyBeanMethods = false)
  static class Delivery {

    @Bean
    MessageVerifierSender<ContractVerifierMessage> delivery(
        List<EventHandler> handlers, JsonMapper json, TransactionTemplate transaction) {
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
          transaction.executeWithoutResult(_ ->
              handlers.stream()
                  .filter(handler -> handler.types().contains(event.type()))
                  .forEach(handler -> handler.handle(event)));
        }
      };
    }
  }
}
