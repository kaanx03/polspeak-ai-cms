package com.polspeak.gateway;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.WebSocketHandshakeException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "eureka.client.enabled=false",
      "polspeak.request-limit.per-second=1",
      "polspeak.request-limit.burst=30",
      "spring.cloud.gateway.server.webflux.httpclient.response-timeout=500ms"
    })
class GatewayTest {

  @Container
  @ServiceConnection(name = "redis")
  static final GenericContainer<?> REDIS =
      new GenericContainer<>("redis:8.6-alpine").withExposedPorts(6379);

  /** Stands for user-service and content-service. The other services are down. */
  private static final WireMockServer SERVICE = start();

  /** Stands for the frontend. */
  private static final WireMockServer FRONTEND = start();

  private static final RSAKey KEY = newKey();

  @LocalServerPort private int port;
  @Autowired private ReactiveStringRedisTemplate redis;

  private final String user = UUID.randomUUID().toString();
  private WebTestClient client;

  @DynamicPropertySource
  static void addresses(DynamicPropertyRegistry properties) {
    String instances = "spring.cloud.discovery.client.simple.instances.";
    properties.add(instances + "user-service[0].uri", SERVICE::baseUrl);
    properties.add(instances + "content-service[0].uri", SERVICE::baseUrl);
    properties.add(instances + "notification-service[0].uri", SERVICE::baseUrl);
    properties.add(instances + "ai-service[0].uri", () -> "http://localhost:1");
    properties.add("polspeak.frontend-url", FRONTEND::baseUrl);
    properties.add("polspeak.jwks-uri", () -> SERVICE.baseUrl() + "/.well-known/jwks.json");
  }

  @BeforeEach
  void answerEverything() {
    SERVICE.resetAll();
    FRONTEND.resetAll();
    SERVICE.stubFor(any(anyUrl()).willReturn(okJson("{}")));
    SERVICE.stubFor(
        get("/.well-known/jwks.json").willReturn(okJson(new JWKSet(KEY.toPublicJWK()).toString())));
    FRONTEND.stubFor(any(anyUrl()).willReturn(aResponse().withBody("page")));
    client = WebTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
  }

  @AfterAll
  static void stop() {
    SERVICE.stop();
    FRONTEND.stop();
  }

  // Session

  @Test
  void turnsTheSessionCookieIntoABearerToken() throws Exception {
    String token = token(0, Duration.ofHours(1));

    client
        .get()
        .uri("/api/v1/lessons?level=A1")
        .cookie("POLSPEAK_SESSION", token)
        .header("X-Forwarded-For", "1.2.3.4")
        .exchange()
        .expectStatus()
        .isOk();

    SERVICE.verify(
        getRequestedFor(urlEqualTo("/api/v1/lessons?level=A1"))
            .withHeader(HttpHeaders.AUTHORIZATION, equalTo("Bearer " + token))
            .withHeader(HttpHeaders.COOKIE, absent())
            .withHeader("X-Forwarded-For", equalTo("127.0.0.1")));
  }

  @Test
  void withoutAValidSessionNothingReachesAService() throws Exception {
    String expired = token(0, Duration.ofHours(-1));
    client.get().uri("/api/v1/lessons").exchange().expectStatus().isUnauthorized();
    for (String wrong : new String[] {expired, "not.a.token"}) {
      client
          .get()
          .uri("/api/v1/lessons")
          .cookie("POLSPEAK_SESSION", wrong)
          .exchange()
          .expectStatus()
          .isUnauthorized()
          .expectHeader()
          .contentType(MediaType.APPLICATION_PROBLEM_JSON);
    }
    SERVICE.verify(0, getRequestedFor(urlEqualTo("/api/v1/lessons")));
  }

  @Test
  void onlyKnownPagesCanOpenAWebSocket() throws Exception {
    String token = token(0, Duration.ofHours(1));

    assertThat(openWebSocket(token, "https://other.example")).isEqualTo(403);
    SERVICE.verify(0, anyRequestedFor(urlEqualTo("/ws")));

    assertThat(openWebSocket(token, "http://localhost:3000")).isEqualTo(101);
  }

  @Test
  void anExpiredSessionDoesNotStopANewSignIn() throws Exception {
    client
        .post()
        .uri("/api/v1/auth/login")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(0, Duration.ofHours(-1)))
        .exchange()
        .expectStatus()
        .isOk();
  }

  @Test
  void refusesSessionsThatHaveEnded() throws Exception {
    String token = token(1, Duration.ofHours(1));
    read(token, HttpStatus.OK);

    redis.opsForValue().set("session:min-version:" + user, "2").block();
    read(token, HttpStatus.UNAUTHORIZED);
    String newer = token(2, Duration.ofHours(1));
    read(newer, HttpStatus.OK);

    String id = SignedJWT.parse(newer).getJWTClaimsSet().getJWTID();
    redis.opsForValue().set("session:ended:" + id, "1").block();
    read(newer, HttpStatus.UNAUTHORIZED);
  }

  // CSRF

  @Test
  void aChangeWithTheCookieNeedsTheCsrfToken() throws Exception {
    String token = token(0, Duration.ofHours(1));
    var cookies =
        client
            .get()
            .uri("/api/v1/lessons")
            .cookie("POLSPEAK_SESSION", token)
            .exchange()
            .expectStatus()
            .isOk()
            .returnResult(String.class)
            .getResponseCookies();
    var csrfCookie = cookies.getFirst("XSRF-TOKEN");
    assertThat(csrfCookie.isHttpOnly()).isFalse();

    change(token, csrfCookie.getValue(), null, HttpStatus.FORBIDDEN);
    change(token, csrfCookie.getValue(), "something else", HttpStatus.FORBIDDEN);
    change(token, csrfCookie.getValue(), csrfCookie.getValue(), HttpStatus.OK);
  }

  @Test
  void aBearerTokenNeedsNoCsrfToken() throws Exception {
    client
        .post()
        .uri("/api/v1/lessons")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(0, Duration.ofHours(1)))
        .exchange()
        .expectStatus()
        .isOk();
  }

  // Routes

  @ParameterizedTest
  @ValueSource(
      strings = {
        "/internal/service-tokens",
        "/api/v1/unknown",
        "/actuator/env",
        "/.well-known/jwks.json",
        "/api/v1/lessons/../../../internal/lessons",
        "/api/v1/lessons/%2e%2e/%2e%2e/%2e%2e/internal/lessons",
        "/api/v1/lessons/..%2f..%2f..%2finternal/lessons"
      })
  void internalAndUnknownAddressesAreNotPassedOn(String path) throws Exception {
    int status =
        client
            .get()
            .uri(java.net.URI.create("http://localhost:" + port + path))
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(0, Duration.ofHours(1)))
            .exchange()
            .returnResult(String.class)
            .getStatus()
            .value();

    assertThat(status).isIn(400, 404);
    FRONTEND.verify(0, anyRequestedFor(anyUrl()));
    assertThat(SERVICE.getAllServeEvents())
        .allMatch(e -> e.getRequest().getUrl().equals("/.well-known/jwks.json"));
  }

  @Test
  void everythingElseComesFromTheFrontend() {
    client
        .get()
        .uri("/lessons/a1")
        .exchange()
        .expectStatus()
        .isOk()
        .expectBody(String.class)
        .isEqualTo("page");
  }

  // Failures

  @ParameterizedTest
  @ValueSource(strings = {"/api/v1/ai/usage", "/api/v1/students"})
  void aServiceThatIsDownGetsAReadableAnswer(String path) throws Exception {
    client
        .get()
        .uri(path)
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(0, Duration.ofHours(1)))
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE)
        .expectHeader()
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .expectBody()
        .jsonPath("$.detail")
        .value(String.class, detail -> assertThat(detail).contains("not available right now"));
  }

  @Test
  void aServiceThatHangsIsCutOff() throws Exception {
    SERVICE.stubFor(get("/api/v1/search").willReturn(okJson("{}").withFixedDelay(2_000)));
    client
        .get()
        .uri("/api/v1/search")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(0, Duration.ofHours(1)))
        .exchange()
        .expectStatus()
        .isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
  }

  @Test
  void anUploadMayTakeLonger() throws Exception {
    SERVICE.stubFor(post("/api/v1/media/files").willReturn(okJson("{}").withFixedDelay(1_000)));
    client
        .post()
        .uri("/api/v1/media/files")
        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(0, Duration.ofHours(1)))
        .exchange()
        .expectStatus()
        .isOk();
  }

  // Limits and request ids

  @Test
  void tooManyRequestsOfOneUserAreRefused() throws Exception {
    String token = token(0, Duration.ofHours(1));
    int refused = 0;
    for (int i = 0; i < 40; i++) {
      var result =
          client
              .get()
              .uri("/api/v1/lessons")
              .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
              .exchange()
              .returnResult(String.class);
      if (result.getStatus().value() == 429) {
        refused++;
        assertThat(result.getResponseHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("1");
      }
    }
    assertThat(refused).isBetween(1, 10);
  }

  @Test
  void oneRequestIdIsSharedByAllServices() throws Exception {
    SERVICE.stubFor(
        get("/api/v1/lessons").willReturn(okJson("{}").withHeader("X-Request-Id", "from-service")));
    var ids =
        client
            .get()
            .uri("/api/v1/lessons")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token(0, Duration.ofHours(1)))
            .exchange()
            .returnResult(String.class)
            .getResponseHeaders()
            .get("X-Request-Id");
    assertThat(ids).hasSize(1);

    SERVICE.verify(
        getRequestedFor(urlEqualTo("/api/v1/lessons"))
            .withHeader("X-Request-Id", equalTo(ids.getFirst())));
  }

  private void read(String token, HttpStatus expected) {
    client
        .get()
        .uri("/api/v1/lessons")
        .cookie("POLSPEAK_SESSION", token)
        .exchange()
        .expectStatus()
        .isEqualTo(expected);
  }

  /** Returns the status of the answer, 101 for a connection that was opened. */
  private int openWebSocket(String token, String origin) throws InterruptedException {
    try (HttpClient browser = HttpClient.newHttpClient()) {
      browser
          .newWebSocketBuilder()
          .header(HttpHeaders.ORIGIN, origin)
          .header(HttpHeaders.COOKIE, "POLSPEAK_SESSION=" + token)
          .buildAsync(URI.create("ws://localhost:" + port + "/ws"), new WebSocket.Listener() {})
          .get()
          .abort();
      return HttpStatus.SWITCHING_PROTOCOLS.value();
    } catch (ExecutionException e) {
      if (e.getCause() instanceof WebSocketHandshakeException refused) {
        return refused.getResponse().statusCode();
      }
      throw new AssertionError(e.getCause());
    }
  }

  private void change(String token, String csrfCookie, String csrfHeader, HttpStatus expected) {
    client
        .post()
        .uri("/api/v1/lessons")
        .cookie("POLSPEAK_SESSION", token)
        .cookie("XSRF-TOKEN", csrfCookie)
        .headers(h -> {
          if (csrfHeader != null) {
            h.set("X-XSRF-TOKEN", csrfHeader);
          }
        })
        .exchange()
        .expectStatus()
        .isEqualTo(expected);
  }

  private String token(int sessionVersion, Duration lifetime) throws JOSEException {
    Instant now = Instant.now();
    var claims =
        new JWTClaimsSet.Builder()
            .jwtID(UUID.randomUUID().toString())
            .subject(user)
            .claim("role", "TEACHER")
            .claim("ver", sessionVersion)
            .expirationTime(Date.from(now.plus(lifetime)))
            .build();
    var jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY.getKeyID()).build(), claims);
    jwt.sign(new RSASSASigner(KEY));
    return jwt.serialize();
  }

  private static WireMockServer start() {
    var server = new WireMockServer(WireMockConfiguration.options().dynamicPort());
    server.start();
    return server;
  }

  private static RSAKey newKey() {
    try {
      return new RSAKeyGenerator(2048).keyID("test").generate();
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    }
  }
}
