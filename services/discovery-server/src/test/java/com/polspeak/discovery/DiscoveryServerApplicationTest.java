package com.polspeak.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DiscoveryServerApplicationTest {

  @LocalServerPort private int port;
  private RestClient client;

  @BeforeEach
  void connect() {
    client = RestClient.create("http://localhost:" + port);
  }

  @Test
  void reportsHealthy() {
    assertThat(client.get().uri("/actuator/health").retrieve().body(String.class))
        .contains("\"status\":\"UP\"");
  }

  @Test
  void aServiceRegistersAndIsFoundByName() {
    client
        .post()
        .uri("/eureka/apps/TEST-SERVICE")
        .contentType(MediaType.APPLICATION_JSON)
        .body(
            """
            {"instance": {"instanceId": "test:1", "hostName": "localhost", "app": "TEST-SERVICE",
              "ipAddr": "127.0.0.1", "status": "UP", "port": {"$": 1, "@enabled": "true"},
              "dataCenterInfo": {
                "@class": "com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo",
                "name": "MyOwn"}}}
            """)
        .retrieve()
        .toBodilessEntity();

    String found =
        client
            .get()
            .uri("/eureka/apps/TEST-SERVICE")
            .accept(MediaType.APPLICATION_JSON)
            .retrieve()
            .body(String.class);
    assertThat(found).contains("test:1", "\"status\":\"UP\"");
  }
}
