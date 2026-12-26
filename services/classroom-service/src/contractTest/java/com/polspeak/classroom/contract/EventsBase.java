package com.polspeak.classroom.contract;

import com.polspeak.classroom.ClassroomServiceApplication;
import com.polspeak.classroom.api.model.HomeworkFileDto;
import com.polspeak.classroom.api.model.NewHomeworkDto;
import com.polspeak.classroom.homework.application.CreateHomeworkUseCase;
import com.polspeak.classroom.homework.application.DeleteHomeworkUseCase;
import com.polspeak.classroom.student.application.DeleteStudentUseCase;
import com.polspeak.classroom.student.domain.CefrLevel;
import com.polspeak.classroom.student.domain.Student;
import com.polspeak.classroom.student.domain.StudentRepository;
import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.CurrentUser;
import java.time.Clock;
import java.time.LocalDate;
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
      "polspeak.service-account.secret=unused",
      "eureka.client.enabled=false"
    })
public abstract class EventsBase {

  private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000001");

  @ServiceConnection
  static final PostgreSQLContainer DATABASE = new PostgreSQLContainer("postgres:18.7-alpine");

  static {
    DATABASE.start();
  }

  @Autowired private StudentRepository students;
  @Autowired private CreateHomeworkUseCase homework;
  @Autowired private DeleteStudentUseCase deletion;
  @Autowired private DeleteHomeworkUseCase homeworkDeletion;
  @Autowired private Clock clock;

  protected void assignHomework() {
    homework.create(
        OWNER,
        new NewHomeworkDto(studentWithLogin().getId(), "Essay").dueDate(LocalDate.of(2027, 1, 20)));
  }

  protected void deleteHomework() {
    var file =
        new HomeworkFileDto("a.pdf", "/api/v1/media/files/5d6e7f80-9a1b-4c2d-8e3f-4a5b6c7d8e9f");
    var link = new HomeworkFileDto("b.pdf", "https://example.org/b.pdf");
    var task =
        homework.create(
            OWNER,
            new NewHomeworkDto(studentWithLogin().getId(), "Essay")
                .teacherFiles(List.of(file, link)));
    homeworkDeletion.delete(new CurrentUser(OWNER, "TEACHER"), task.getId());
  }

  protected void deleteStudent() {
    deletion.delete(OWNER, studentWithLogin().getId());
  }

  private Student studentWithLogin() {
    var student =
        new Student(UUID.randomUUID(), OWNER, "Ada Example", CefrLevel.B1, clock.instant());
    student.linkLogin(UUID.randomUUID(), clock.instant());
    return students.save(student);
  }

  @TestConfiguration(proxyBeanMethods = false)
  @Import(ClassroomServiceApplication.class)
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
              UUID.randomUUID(), type, 1, clock.instant(), "classroom-service", ownerId, payload);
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
