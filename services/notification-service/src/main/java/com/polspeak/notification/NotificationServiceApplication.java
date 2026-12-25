package com.polspeak.notification;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class NotificationServiceApplication {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  static void main(String[] args) {
    SpringApplication.run(NotificationServiceApplication.class, args);
  }
}
