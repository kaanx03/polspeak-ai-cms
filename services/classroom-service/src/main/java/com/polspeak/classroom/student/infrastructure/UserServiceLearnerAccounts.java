package com.polspeak.classroom.student.infrastructure;

import com.polspeak.classroom.ServiceClients;
import com.polspeak.classroom.client.user.LearnerAccountsApi;
import com.polspeak.classroom.client.user.model.LearnerAccountDto;
import com.polspeak.classroom.client.user.model.NewLearnerAccountDto;
import com.polspeak.classroom.student.domain.LearnerAccounts;
import com.polspeak.common.web.ServiceCalls;
import com.polspeak.common.web.ServiceUnavailableException;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
class UserServiceLearnerAccounts implements LearnerAccounts {

  private final ServiceCalls calls;

  UserServiceLearnerAccounts(ServiceCalls calls) {
    this.calls = calls;
  }

  @Override
  public Account create(UUID learnerId, String email, String password, String displayName) {
    var request = new NewLearnerAccountDto(learnerId, email, password, displayName);
    try {
      LearnerAccountDto account =
          calls.call(
              "user-service",
              client ->
                  Objects.requireNonNull(
                      ServiceClients.of(client, "user-service", LearnerAccountsApi.class)
                          .createLearnerAccount(request)
                          .getBody()));
      return new Account(account.getUserId(), account.getEmail());
    } catch (HttpClientErrorException.Conflict e) {
      throw new EmailInUseException();
    } catch (HttpClientErrorException e) {
      throw new RejectedException();
    } catch (ServiceUnavailableException e) {
      throw new UnavailableException(e);
    }
  }
}
