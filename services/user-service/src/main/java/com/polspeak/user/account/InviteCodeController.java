package com.polspeak.user.account;

import com.polspeak.user.api.InviteCodesApi;
import com.polspeak.user.api.model.InviteCodeDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
class InviteCodeController implements InviteCodesApi {

  private final UserService users;

  InviteCodeController(UserService users) {
    this.users = users;
  }

  @Override
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<InviteCodeDto> createInviteCode() {
    InviteCode code = users.createInviteCode();
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(new InviteCodeDto(code.getCode(), code.getExpiresAt()));
  }
}
