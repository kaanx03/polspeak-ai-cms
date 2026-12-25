package com.polspeak.classroom;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableConfigurationProperties(ServiceAddresses.class)
public class ClassroomServiceApplication {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  static void main(String[] args) {
    SpringApplication.run(ClassroomServiceApplication.class, args);
  }
}
