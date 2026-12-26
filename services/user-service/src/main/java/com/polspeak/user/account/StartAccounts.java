package com.polspeak.user.account;

import com.polspeak.user.UserProperties;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Creates the first administrator and, for demonstrations, a teacher. */
@Component
class StartAccounts implements ApplicationRunner {

  /** Known to the other services, whose demonstration data belongs to this teacher. */
  static final UUID DEMO_TEACHER = UUID.fromString("00000000-0000-4000-8000-000000000001");

  private static final Logger LOG = LoggerFactory.getLogger(StartAccounts.class);

  private final UserRepository users;
  private final PasswordEncoder passwords;
  private final UserProperties.StartAccounts settings;
  private final Clock clock;

  StartAccounts(
      UserRepository users, PasswordEncoder passwords, UserProperties properties, Clock clock) {
    this.users = users;
    this.passwords = passwords;
    this.settings = properties.startAccounts();
    this.clock = clock;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (!users.existsByRole(UserRole.ADMIN)) {
      save(
          UUID.randomUUID(),
          settings.adminEmail(),
          settings.adminPassword(),
          "Administrator",
          UserRole.ADMIN);
      LOG.info("Created the first administrator");
    }
    if (settings.demo() && !users.existsById(DEMO_TEACHER)) {
      if (settings.demoPassword().isBlank()) {
        throw new IllegalStateException("DEMO_PASSWORD is needed when DEMO_DATA is true");
      }
      save(
          DEMO_TEACHER,
          "teacher@polspeak.local",
          settings.demoPassword(),
          "Demo Teacher",
          UserRole.TEACHER);
      LOG.info("Created the demonstration teacher");
    }
  }

  private void save(UUID id, String email, String password, String name, UserRole role) {
    users.save(
        new User(
            id,
            UserService.normalize(email),
            passwords.encode(password),
            name,
            role,
            UserStatus.ACTIVE,
            clock.instant()));
  }
}
