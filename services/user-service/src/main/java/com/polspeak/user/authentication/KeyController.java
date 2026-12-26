package com.polspeak.user.authentication;

import com.polspeak.user.api.KeysApi;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class KeyController implements KeysApi {

  private final TokenService tokens;

  KeyController(TokenService tokens) {
    this.tokens = tokens;
  }

  @Override
  public ResponseEntity<Map<String, Object>> getPublicKeys() {
    return ResponseEntity.ok(tokens.publicKeys());
  }
}
