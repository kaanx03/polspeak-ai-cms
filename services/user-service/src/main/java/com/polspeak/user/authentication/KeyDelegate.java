package com.polspeak.user.authentication;

import com.polspeak.user.api.KeysApiDelegate;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
class KeyDelegate implements KeysApiDelegate {

  private final TokenService tokens;

  KeyDelegate(TokenService tokens) {
    this.tokens = tokens;
  }

  @Override
  public ResponseEntity<Map<String, Object>> getPublicKeys() {
    return ResponseEntity.ok(tokens.publicKeys());
  }
}
