package com.polspeak.user.account;

import com.polspeak.user.api.LearnerAccountsApi;
import com.polspeak.user.api.model.LearnerAccountDto;
import com.polspeak.user.api.model.NewLearnerAccountDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
class LearnerAccountController implements LearnerAccountsApi {

  private final UserService users;

  LearnerAccountController(UserService users) {
    this.users = users;
  }

  @Override
  @PreAuthorize("hasRole('SERVICE')")
  public ResponseEntity<LearnerAccountDto> createLearnerAccount(NewLearnerAccountDto request) {
    User user =
        users.createLearnerAccount(
            request.getLearnerId(),
            request.getEmail(),
            request.getPassword(),
            request.getDisplayName());
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new LearnerAccountDto(user.getId(), user.getEmail()));
  }
}
