package com.polspeak.classroom.student.infrastructure;

import com.polspeak.classroom.ServiceAddresses;
import com.polspeak.classroom.student.domain.LearnerAccounts;
import com.polspeak.common.web.ServiceTokens;
import java.net.http.HttpClient;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@Component
class UserServiceLearnerAccounts implements LearnerAccounts {

  private final RestClient client;
  private final ServiceTokens tokens;

  UserServiceLearnerAccounts(
      RestClient.Builder builder, ServiceTokens tokens, ServiceAddresses addresses) {
    var factory =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().connectTimeout(addresses.connectTimeout()).build());
    factory.setReadTimeout(addresses.readTimeout());
    this.client = builder.baseUrl(addresses.userUrl()).requestFactory(factory).build();
    this.tokens = tokens;
  }

  @JsonNaming(SnakeCaseStrategy.class)
  private record Request(UUID learnerId, String email, String password, String displayName) {}

  @JsonNaming(SnakeCaseStrategy.class)
  private record Response(UUID userId, String email) {}

  @Override
  public Account create(UUID learnerId, String email, String password, String displayName) {
    String authorization = authorization();
    try {
      Response response =
          client
              .post()
              .uri("/internal/learner-accounts")
              .header(HttpHeaders.AUTHORIZATION, authorization)
              .contentType(MediaType.APPLICATION_JSON)
              .body(new Request(learnerId, email, password, displayName))
              .retrieve()
              .body(Response.class);
      if (response == null) {
        throw new IllegalStateException("The answer of user-service was empty");
      }
      return new Account(response.userId(), response.email());
    } catch (HttpClientErrorException.Conflict e) {
      throw new EmailInUseException();
    } catch (HttpClientErrorException.BadRequest
        | HttpClientErrorException.UnprocessableContent e) {
      throw new RejectedException();
    } catch (RuntimeException e) {
      throw new UnavailableException(e);
    }
  }

  /** Kept apart, so that a failure here is not taken for an answer to the request itself. */
  private String authorization() {
    try {
      return tokens.bearer();
    } catch (RuntimeException e) {
      throw new UnavailableException(e);
    }
  }
}
