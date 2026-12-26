package com.polspeak.classroom.student.infrastructure;

import com.polspeak.classroom.student.domain.LearnerAccounts;
import com.polspeak.common.web.ServiceCalls;
import com.polspeak.common.web.ServiceUnavailableException;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonNaming;

@Component
class UserServiceLearnerAccounts implements LearnerAccounts {

  private final ServiceCalls calls;

  UserServiceLearnerAccounts(ServiceCalls calls) {
    this.calls = calls;
  }

  @JsonNaming(SnakeCaseStrategy.class)
  private record Request(UUID learnerId, String email, String password, String displayName) {}

  @JsonNaming(SnakeCaseStrategy.class)
  private record Response(UUID userId, String email) {}

  @Override
  public Account create(UUID learnerId, String email, String password, String displayName) {
    try {
      Response response =
          calls.call(
              "user-service",
              client ->
                  client
                      .post()
                      .uri("http://user-service/internal/learner-accounts")
                      .contentType(MediaType.APPLICATION_JSON)
                      .body(new Request(learnerId, email, password, displayName))
                      .retrieve()
                      .requiredBody(Response.class));
      return new Account(response.userId(), response.email());
    } catch (HttpClientErrorException.Conflict e) {
      throw new EmailInUseException();
    } catch (HttpClientErrorException e) {
      throw new RejectedException();
    } catch (ServiceUnavailableException e) {
      throw new UnavailableException(e);
    }
  }
}
