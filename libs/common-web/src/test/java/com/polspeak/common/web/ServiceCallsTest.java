package com.polspeak.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

class ServiceCallsTest {

  private static final Duration PAUSE = Duration.ofMillis(200);

  private final RestClient.Builder builder = RestClient.builder();
  private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
  private final ServiceCalls calls = new ServiceCalls(builder.build(), PAUSE);

  @Test
  void aFailingServiceIsLeftAloneForAWhile() throws InterruptedException {
    server
        .expect(ExpectedCount.times(5), anything())
        .andRespond(withStatus(HttpStatus.BAD_GATEWAY));
    server
        .expect(ExpectedCount.once(), anything())
        .andRespond(withSuccess("fine", MediaType.TEXT_PLAIN));

    for (int i = 0; i < 8; i++) {
      assertThatThrownBy(this::ask).isInstanceOf(ServiceUnavailableException.class);
    }
    Thread.sleep(PAUSE.plusMillis(50));

    assertThat(ask()).isEqualTo("fine");
    server.verify();
  }

  @Test
  void aRefusedRequestIsAnAnswer() {
    server.expect(ExpectedCount.times(8), anything()).andRespond(withStatus(HttpStatus.CONFLICT));

    for (int i = 0; i < 8; i++) {
      assertThatThrownBy(this::ask).isInstanceOf(HttpClientErrorException.Conflict.class);
    }
    server.verify();
  }

  @Test
  void aRefusedTokenIsNotAnAnswer() {
    server.expect(anything()).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

    assertThatThrownBy(this::ask).isInstanceOf(ServiceUnavailableException.class);
  }

  private String ask() {
    return calls.call(
        "other-service",
        client -> client.get().uri("http://other-service/").retrieve().requiredBody(String.class));
  }
}
