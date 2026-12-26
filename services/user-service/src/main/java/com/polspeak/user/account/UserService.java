package com.polspeak.user.account;

import com.polspeak.common.events.EventPublisher;
import com.polspeak.common.web.ProblemException;
import com.polspeak.user.UserProperties;
import com.polspeak.user.authentication.EndedSessions;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {

  private final UserRepository users;
  private final InviteCodeRepository inviteCodes;
  private final PasswordEncoder passwords;
  private final EndedSessions endedSessions;
  private final EventPublisher events;
  private final UserProperties properties;
  private final Clock clock;
  private final SecureRandom random = new SecureRandom();

  UserService(
      UserRepository users,
      InviteCodeRepository inviteCodes,
      PasswordEncoder passwords,
      EndedSessions endedSessions,
      EventPublisher events,
      UserProperties properties,
      Clock clock) {
    this.users = users;
    this.inviteCodes = inviteCodes;
    this.passwords = passwords;
    this.endedSessions = endedSessions;
    this.events = events;
    this.properties = properties;
    this.clock = clock;
  }

  /** E-mail addresses are compared without regard to case. */
  public static String normalize(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }

  public User register(
      String email, String password, String displayName, @Nullable String inviteCode) {
    if (inviteCode == null || inviteCode.isBlank()) {
      return create(email, password, displayName, UserRole.TEACHER, UserStatus.PENDING);
    }
    InviteCode code =
        inviteCodes
            .findById(inviteCode.strip())
            .filter(c -> c.isUsable(clock.instant()))
            .orElseThrow(() ->
                new ProblemException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "This invite code is not valid or was already used."));
    User user = create(email, password, displayName, UserRole.TEACHER, UserStatus.ACTIVE);
    code.use(user.getId(), clock.instant());
    return user;
  }

  public User create(
      String email, String password, String displayName, UserRole role, UserStatus status) {
    String address = normalize(email);
    if (users.existsByEmail(address)) {
      throw emailInUse();
    }
    var user =
        new User(
            UUID.randomUUID(),
            address,
            hash(password),
            displayName.strip(),
            role,
            status,
            clock.instant());
    try {
      users.saveAndFlush(user);
    } catch (DataIntegrityViolationException e) {
      throw emailInUse(); // two requests with the same address at the same moment
    }
    events.publish("user.registered", user.getId(), null, new UserRegistered(user.getId(), role));
    return user;
  }

  /** Repeating this for the same student returns the first account, so a caller can try again. */
  public User createLearnerAccount(
      UUID learnerId, String email, String password, String displayName) {
    return users
        .findByLearnerId(learnerId)
        .orElseGet(() -> {
          User user = create(email, password, displayName, UserRole.STUDENT, UserStatus.ACTIVE);
          user.linkLearner(learnerId);
          return user;
        });
  }

  @Transactional(readOnly = true)
  public User get(UUID id) {
    return users
        .findById(id)
        .orElseThrow(
            () -> new ProblemException(HttpStatus.NOT_FOUND, "This account does not exist."));
  }

  @Transactional(readOnly = true)
  public Page<User> list(@Nullable UserRole role, @Nullable UserStatus status, int page, int size) {
    var newestFirst = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"));
    return users.search(role, status, PageRequest.of(page, size, newestFirst));
  }

  public User rename(UUID id, String displayName) {
    User user = get(id);
    user.rename(displayName.strip());
    return user;
  }

  public User update(
      UUID id, @Nullable String displayName, @Nullable UserRole role, @Nullable UserStatus status) {
    User user = get(id);
    boolean newRole = role != null && role != user.getRole();
    boolean newStatus = status != null && status != user.getStatus();
    boolean accessChanges = newRole || newStatus;
    if (accessChanges) {
      keepOneAdmin(user);
    }
    if (displayName != null) {
      user.rename(displayName.strip());
    }
    if (role != null) {
      user.changeRole(role);
    }
    if (status != null) {
      user.changeStatus(status);
    }
    if (accessChanges) {
      endAllSessions(user);
    }
    return user;
  }

  public void delete(UUID id) {
    delete(get(id));
  }

  /** A student without a login needs nothing. */
  void deleteLearnerAccount(UUID learnerId) {
    users.findByLearnerId(learnerId).ifPresent(this::delete);
  }

  private void delete(User user) {
    keepOneAdmin(user);
    endAllSessions(user);
    users.delete(user);
  }

  public void endAllSessions(UUID id) {
    endAllSessions(get(id));
  }

  public User changePassword(UUID id, String newPassword) {
    User user = get(id);
    user.changePasswordHash(hash(newPassword));
    endAllSessions(user);
    return user;
  }

  public InviteCode createInviteCode() {
    byte[] bytes = new byte[12];
    random.nextBytes(bytes);
    String code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    return inviteCodes.save(
        new InviteCode(code, clock.instant().plus(properties.inviteCodeLifetime())));
  }

  private void endAllSessions(User user) {
    user.endAllSessions();
    users.flush(); // a conflict has to surface before the sessions end
    endedSessions.endBefore(user.getId(), user.getSessionVersion());
  }

  private void keepOneAdmin(User user) {
    if (user.isActiveAdmin() && users.lockActiveAdmins().size() == 1) {
      throw new ProblemException(
          HttpStatus.CONFLICT, "The last active administrator cannot be removed.");
    }
  }

  private String hash(String password) {
    // BCrypt reads only 72 bytes, and a letter such as "ż" takes two.
    if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
      throw new ProblemException(HttpStatus.UNPROCESSABLE_CONTENT, "This password is too long.");
    }
    return passwords.encode(password);
  }

  private static ProblemException emailInUse() {
    return new ProblemException(HttpStatus.CONFLICT, "This e-mail address is already used.");
  }
}
