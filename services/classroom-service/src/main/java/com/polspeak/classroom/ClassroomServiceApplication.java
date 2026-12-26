package com.polspeak.classroom;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ClassroomServiceApplication {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  static void main(String[] args) {
    SpringApplication.run(ClassroomServiceApplication.class, args);
  }
}
