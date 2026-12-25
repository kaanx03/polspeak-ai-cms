package com.polspeak.notification;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Repeats the API tests with the real database. */
@SpringBootTest(
    properties = {
      "spring.datasource.password=replaced-by-the-container",
      "polspeak.events.enabled=false"
    })
@ActiveProfiles(
    profiles = {},
    inheritProfiles = false)
@Import(Containers.class)
class NotificationApiWithPostgresTest extends NotificationApiTest {}
