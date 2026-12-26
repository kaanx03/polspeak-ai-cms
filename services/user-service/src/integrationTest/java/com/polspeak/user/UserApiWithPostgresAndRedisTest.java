package com.polspeak.user;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Repeats every API test with the real database and Redis. */
@SpringBootTest(
    properties = {
      "spring.datasource.password=replaced-by-the-container",
      "polspeak.events.enabled=false",
      "polspeak.token.private-key=generate",
      "polspeak.start-accounts.admin-email=admin@polspeak.local",
      "polspeak.start-accounts.admin-password=only-for-this-test",
      "polspeak.service-accounts.classroom-service=" + UserApiTest.SERVICE_SECRET,
      "polspeak.service-accounts.ai-service="
    })
@ActiveProfiles(
    profiles = {},
    inheritProfiles = false)
@Import(Containers.class)
class UserApiWithPostgresAndRedisTest extends UserApiTest {

  @Override
  protected String adminPassword() {
    return "only-for-this-test";
  }
}
