package com.polspeak.user.authentication;

import com.polspeak.common.web.ProblemException;
import com.polspeak.user.account.User;
import com.polspeak.user.account.UserRepository;
import com.polspeak.user.account.UserService;
import com.polspeak.user.account.UserStatus;
import java.time.Clock;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
class AuthenticationService {

  private final UserRepository users;
  private final UserService accounts;
  private final PasswordEncoder passwords;
  private final SignInLimiter limiter;
  private final Clock clock;
  private final String unknownUserHash;

  AuthenticationService(
      UserRepository users,
      UserService accounts,
      PasswordEncoder passwords,
      SignInLimiter limiter,
      Clock clock) {
    this.users = users;
    this.accounts = accounts;
    this.passwords = passwords;
    this.limiter = limiter;
    this.clock = clock;
    this.unknownUserHash = passwords.encode(UUID.randomUUID().toString());
  }

  User signIn(String email, String password, String address) {
    String account = UserService.normalize(email);
    refuseDuringPause(account, address);
    User user = users.findByEmail(account).orElse(null);
    // An unknown account takes as long as a known one, so the time does not reveal which exist.
    boolean correct =
        passwords.matches(password, user == null ? unknownUserHash : user.getPasswordHash());
    if (user == null || !correct) {
      limiter.failed(account, address, clock.instant());
      throw new ProblemException(HttpStatus.UNAUTHORIZED, "Incorrect e-mail or password.");
    }
    limiter.succeeded(account);
    if (user.getStatus() != UserStatus.ACTIVE) {
      throw new ProblemException(
          HttpStatus.FORBIDDEN,
          user.getStatus() == UserStatus.PENDING
              ? "This account is waiting for approval by an administrator."
              : "This account is closed.");
    }
    return user;
  }

  /** Returns the user with a new session version, so that a new token can be issued. */
  User changePassword(UUID id, String currentPassword, String newPassword, String address) {
    User user = accounts.get(id);
    refuseDuringPause(user.getEmail(), address);
    if (!passwords.matches(currentPassword, user.getPasswordHash())) {
      limiter.failed(user.getEmail(), address, clock.instant());
      throw new ProblemException(
          HttpStatus.UNPROCESSABLE_CONTENT, "The current password is not correct.");
    }
    limiter.succeeded(user.getEmail());
    return accounts.changePassword(id, newPassword);
  }

  private void refuseDuringPause(String account, String address) {
    Duration pause = limiter.remainingPause(account, address, clock.instant());
    if (pause.isPositive()) {
      long minutes = Math.max(1, pause.plusSeconds(59).toMinutes());
      throw ProblemException.tooManyRequests(
          "Too many failed attempts. Try again in %d %s."
              .formatted(minutes, minutes == 1 ? "minute" : "minutes"),
          pause);
    }
  }
}
