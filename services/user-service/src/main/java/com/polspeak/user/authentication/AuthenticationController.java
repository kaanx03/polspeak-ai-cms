package com.polspeak.user.authentication;

import com.polspeak.common.web.CurrentUser;
import com.polspeak.user.UserProperties;
import com.polspeak.user.account.User;
import com.polspeak.user.account.UserMapper;
import com.polspeak.user.account.UserService;
import com.polspeak.user.api.AuthenticationApi;
import com.polspeak.user.api.model.CredentialsDto;
import com.polspeak.user.api.model.PasswordChangeDto;
import com.polspeak.user.api.model.RegistrationDto;
import com.polspeak.user.api.model.UserDto;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AuthenticationController implements AuthenticationApi {

  static final String COOKIE = "POLSPEAK_SESSION";

  private final AuthenticationService authentication;
  private final UserService accounts;
  private final TokenService tokens;
  private final EndedSessions endedSessions;
  private final UserProperties.Token settings;
  private final HttpServletRequest request; // a proxy for the current request

  AuthenticationController(
      AuthenticationService authentication,
      UserService accounts,
      TokenService tokens,
      EndedSessions endedSessions,
      UserProperties properties,
      HttpServletRequest request) {
    this.authentication = authentication;
    this.accounts = accounts;
    this.tokens = tokens;
    this.endedSessions = endedSessions;
    this.settings = properties.token();
    this.request = request;
  }

  @GetMapping("/.well-known/jwks.json")
  Map<String, Object> publicKeys() {
    return tokens.publicKeys();
  }

  @Override
  public ResponseEntity<UserDto> register(RegistrationDto registration) {
    User user =
        accounts.register(
            registration.getEmail(),
            registration.getPassword(),
            registration.getDisplayName(),
            registration.getInviteCode());
    return ResponseEntity.status(HttpStatus.CREATED).body(UserMapper.toDto(user));
  }

  @Override
  public ResponseEntity<UserDto> login(CredentialsDto credentials) {
    User user =
        authentication.signIn(
            credentials.getEmail(), credentials.getPassword(), request.getRemoteAddr());
    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, cookie(tokens.issue(user), settings.lifetime()))
        .body(UserMapper.toDto(user));
  }

  @Override
  public ResponseEntity<Void> logout() {
    if (SecurityContextHolder.getContext().getAuthentication()
        instanceof JwtAuthenticationToken session) {
      endedSessions.end(session.getToken().getId());
    }
    return signedOut();
  }

  @Override
  public ResponseEntity<Void> logoutAll() {
    accounts.endAllSessions(CurrentUser.get().id());
    return signedOut();
  }

  @Override
  public ResponseEntity<Void> changePassword(PasswordChangeDto change) {
    UUID id = CurrentUser.get().id();
    User user =
        authentication.changePassword(
            id, change.getCurrentPassword(), change.getNewPassword(), request.getRemoteAddr());
    return ResponseEntity.noContent()
        .header(HttpHeaders.SET_COOKIE, cookie(tokens.issue(user), settings.lifetime()))
        .build();
  }

  @Override
  public ResponseEntity<UserDto> getCurrentUser() {
    return ResponseEntity.ok(UserMapper.toDto(accounts.get(CurrentUser.get().id())));
  }

  private ResponseEntity<Void> signedOut() {
    return ResponseEntity.noContent()
        .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
        .build();
  }

  private String cookie(String token, Duration lifetime) {
    return ResponseCookie.from(COOKIE, token)
        .httpOnly(true)
        .secure(settings.secureCookie())
        .sameSite("Strict")
        .path("/")
        .maxAge(lifetime)
        .build()
        .toString();
  }
}
