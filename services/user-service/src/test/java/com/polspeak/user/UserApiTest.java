package com.polspeak.user;

import static org.assertj.core.api.Assertions.assertThat;

import com.polspeak.common.events.EventEnvelope;
import com.polspeak.common.events.EventHandler;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The whole API with the profile "lab": H2, and no other program. */
@SpringBootTest(
    properties = "polspeak.service-accounts.classroom-service=" + UserApiTest.SERVICE_SECRET)
@AutoConfigureMockMvc
@ActiveProfiles("lab")
public class UserApiTest {

  static final String SERVICE_SECRET = "only-for-this-test";

  private static final String PASSWORD = "correct horse battery";

  @Autowired private MockMvcTester mvc;
  @Autowired private JsonMapper json;
  @Autowired private List<EventHandler> eventHandlers;

  private String admin;
  private String email;

  @BeforeEach
  void signInAsAdmin() {
    admin = tokenOf(login("admin@polspeak.local", adminPassword()));
    email = UUID.randomUUID() + "@example.org";
  }

  protected String adminPassword() {
    return "lab-admin-password";
  }

  // Health and tokens

  @Test
  void reportsHealthy() {
    assertThat(send(HttpMethod.GET, "/actuator/health", null, null)).hasStatus(200);
  }

  @Test
  void publishesOnlyThePublicKey() {
    MvcTestResult keys = send(HttpMethod.GET, "/.well-known/jwks.json", null, null);

    assertThat(keys).hasStatus(200);
    JsonNode key = body(keys).get("keys").get(0);
    assertThat(key.get("kty").asString()).isEqualTo("RSA");
    assertThat(key.propertyNames()).doesNotContain("d", "p", "q", "dp", "dq", "qi");
  }

  // Registration

  @Test
  void anInviteCodeActivatesOneRegistration() {
    String code =
        body(send(HttpMethod.POST, "/api/v1/invite-codes", admin, null)).get("code").asString();

    MvcTestResult first = register(email, code);
    assertThat(first).hasStatus(201);
    assertThat(body(first).get("status").asString()).isEqualTo("ACTIVE");
    assertThat(body(first).get("role").asString()).isEqualTo("TEACHER");
    assertThat(first).body().asString().doesNotContain("password", "hash");
    assertThat(login(email, PASSWORD)).hasStatus(200);

    assertThat(register("second-" + email, code)).hasStatus(422);
  }

  @Test
  void aRegistrationWithoutCodeWaitsForApproval() {
    MvcTestResult registered = register(email, null);
    assertThat(body(registered).get("status").asString()).isEqualTo("PENDING");
    assertThat(login(email, PASSWORD)).hasStatus(403);

    String id = body(registered).get("id").asString();
    send(HttpMethod.PATCH, "/api/v1/users/" + id, admin, Map.of("status", "ACTIVE"));

    assertThat(login(email, PASSWORD)).hasStatus(200);
  }

  @Test
  void anEmailCanBeUsedOnceRegardlessOfCase() {
    register(email, null);
    assertThat(register(email.toUpperCase(Locale.ROOT), null)).hasStatus(409);
  }

  @Test
  void aRequestWithInvalidFieldsNamesThem() {
    MvcTestResult result =
        send(
            HttpMethod.POST,
            "/api/v1/auth/register",
            null,
            Map.of("email", "nobody", "password", "short", "display_name", " "));

    assertThat(result).hasStatus(400);
    assertThat(result).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(body(result).get("errors").findValuesAsString("field"))
        .containsExactly("display_name", "email", "password");
  }

  @Test
  void invalidParametersAreNamedToo() {
    MvcTestResult result = send(HttpMethod.GET, "/api/v1/users?size=1000", admin, null);

    assertThat(result).hasStatus(400);
    assertThat(body(result).get("errors").findValuesAsString("field")).containsExactly("size");
  }

  @Test
  void everyAnswerNamesTheCopyThatGaveIt() {
    assertThat(send(HttpMethod.GET, "/api/v1/users", null, null))
        .hasStatus(401)
        .headers()
        .hasValue("X-Instance-Id", "user-service:localhost:8081");
  }

  // Sign-in and sessions

  @Test
  void theSessionCookieCannotBeReadByScripts() {
    String cookie =
        login("admin@polspeak.local", adminPassword())
            .getResponse()
            .getHeader(HttpHeaders.SET_COOKIE);

    assertThat(cookie).startsWith("POLSPEAK_SESSION=").contains("HttpOnly", "SameSite=Strict");
  }

  @Test
  void aWrongPasswordAndAnUnknownAccountLookTheSame() {
    MvcTestResult wrong = login("admin@polspeak.local", "wrong password");
    MvcTestResult unknown = login(email, "wrong password");

    assertThat(wrong).hasStatus(401);
    assertThat(unknown).hasStatus(401);
    assertThat(body(wrong)).isEqualTo(body(unknown));
  }

  @Test
  void repeatedFailuresPauseTheAccountEvenForTheRightPassword() {
    createTeacher();
    for (int i = 0; i < 5; i++) {
      assertThat(login(email, "wrong password")).hasStatus(401);
    }
    MvcTestResult paused = login(email, PASSWORD);

    assertThat(paused).hasStatus(429);
    assertThat(Integer.parseInt(paused.getResponse().getHeader("Retry-After"))).isBetween(1, 900);
    assertThat(body(paused).get("detail").asString()).contains("15 minutes");
  }

  @Test
  void signingOutEndsOnlyThisSession() {
    createTeacher();
    String one = tokenOf(login(email, PASSWORD));
    String two = tokenOf(login(email, PASSWORD));

    assertThat(send(HttpMethod.POST, "/api/v1/auth/logout", one, null)).hasStatus(204);

    assertThat(me(one)).hasStatus(401);
    assertThat(me(two)).hasStatus(200);
  }

  @Test
  void signingOutEverywhereEndsAllSessions() {
    createTeacher();
    String one = tokenOf(login(email, PASSWORD));
    String two = tokenOf(login(email, PASSWORD));

    assertThat(send(HttpMethod.POST, "/api/v1/auth/logout-all", one, null)).hasStatus(204);

    assertThat(me(one)).hasStatus(401);
    assertThat(me(two)).hasStatus(401);
    assertThat(me(tokenOf(login(email, PASSWORD)))).hasStatus(200);
  }

  @Test
  void aNewPasswordEndsEarlierSessionsAndStartsANewOne() {
    createTeacher();
    String old = tokenOf(login(email, PASSWORD));
    var wrong = Map.of("current_password", "not this one", "new_password", "a new password");
    assertThat(send(HttpMethod.POST, "/api/v1/auth/password", old, wrong)).hasStatus(422);

    var right = Map.of("current_password", PASSWORD, "new_password", "a new password");
    MvcTestResult changed = send(HttpMethod.POST, "/api/v1/auth/password", old, right);

    assertThat(changed).hasStatus(204);
    assertThat(me(old)).hasStatus(401);
    assertThat(me(tokenOf(changed))).hasStatus(200);
    assertThat(login(email, PASSWORD)).hasStatus(401);
    assertThat(login(email, "a new password")).hasStatus(200);
  }

  // Roles and administration

  @Test
  void withoutATokenNothingIsShown() {
    assertThat(me(null)).hasStatus(401);
    assertThat(me("not.a.token")).hasStatus(401);
  }

  @Test
  void aTeacherCannotManageAccounts() {
    createTeacher();
    String teacher = tokenOf(login(email, PASSWORD));

    MvcTestResult refused = send(HttpMethod.GET, "/api/v1/users", teacher, null);

    assertThat(refused).hasStatus(403);
    assertThat(refused).hasContentType(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(send(HttpMethod.POST, "/api/v1/invite-codes", teacher, null)).hasStatus(403);
  }

  @Test
  void anAdministratorCreatesReadsChangesAndDeletesAccounts() {
    String path = "/api/v1/users/" + createTeacher();
    assertThat(body(send(HttpMethod.GET, path, admin, null)).get("email").asString())
        .isEqualTo(email);

    var renamed = send(HttpMethod.PATCH, path, admin, Map.of("display_name", "New Name"));
    assertThat(body(renamed).get("display_name").asString()).isEqualTo("New Name");
    assertThat(body(renamed).get("role").asString()).isEqualTo("TEACHER");

    JsonNode teachers =
        body(send(HttpMethod.GET, "/api/v1/users?role=TEACHER&size=100", admin, null));
    assertThat(teachers.get("items").findValuesAsString("email")).contains(email);

    assertThat(send(HttpMethod.DELETE, path, admin, null)).hasStatus(204);
    assertThat(send(HttpMethod.GET, path, admin, null)).hasStatus(404);
  }

  @Test
  void closingAnAccountEndsItsSessions() {
    String id = createTeacher();
    String teacher = tokenOf(login(email, PASSWORD));

    send(HttpMethod.PATCH, "/api/v1/users/" + id, admin, Map.of("status", "DISABLED"));

    assertThat(me(teacher)).hasStatus(401);
    assertThat(login(email, PASSWORD)).hasStatus(403);
  }

  @Test
  void theLastAdministratorStays() {
    String path = "/api/v1/users/" + body(me(admin)).get("id").asString();

    assertThat(send(HttpMethod.DELETE, path, admin, null)).hasStatus(409);
    assertThat(send(HttpMethod.PATCH, path, admin, Map.of("role", "TEACHER"))).hasStatus(409);
  }

  @Test
  void aUserRenamesOnlyThemselves() {
    createTeacher();
    String teacher = tokenOf(login(email, PASSWORD));

    var update = Map.of("display_name", "Changed", "role", "ADMIN");
    MvcTestResult result = send(HttpMethod.PATCH, "/api/v1/users/me", teacher, update);

    assertThat(body(result).get("display_name").asString()).isEqualTo("Changed");
    assertThat(body(result).get("role").asString()).isEqualTo("TEACHER");
  }

  // Other services

  @Test
  void aServiceCreatesTheLoginOfAStudentOnce() {
    String service =
        body(serviceToken("classroom-service", SERVICE_SECRET)).get("token").asString();
    var account =
        Map.of(
            "learner_id",
            UUID.randomUUID(),
            "email",
            email,
            "password",
            PASSWORD,
            "display_name",
            "Test Student");

    MvcTestResult first = send(HttpMethod.POST, "/internal/learner-accounts", service, account);
    MvcTestResult again = send(HttpMethod.POST, "/internal/learner-accounts", service, account);

    assertThat(first).hasStatus(201);
    assertThat(body(again)).isEqualTo(body(first));
    assertThat(body(login(email, PASSWORD)).get("role").asString()).isEqualTo("STUDENT");

    var otherStudent = new HashMap<String, Object>(account);
    otherStudent.put("learner_id", UUID.randomUUID());
    assertThat(send(HttpMethod.POST, "/internal/learner-accounts", service, otherStudent))
        .hasStatus(409);

    learnerDeleted(account.get("learner_id"));
    learnerDeleted(account.get("learner_id")); // a second time changes nothing
    assertThat(login(email, PASSWORD)).hasStatus(401);
  }

  private void learnerDeleted(Object learnerId) {
    JsonNode payload = json.valueToTree(Map.of("learner_id", learnerId));
    eventHandlers.stream()
        .filter(handler -> handler.types().contains("learner.deleted"))
        .forEach(handler ->
            handler.handle(
                new EventEnvelope<>(
                    UUID.randomUUID(),
                    "learner.deleted",
                    1,
                    Instant.now(),
                    "classroom-service",
                    null,
                    payload)));
  }

  @Test
  void onlyServicesReachInternalAddresses() {
    var account =
        Map.of(
            "learner_id",
            UUID.randomUUID(),
            "email",
            email,
            "password",
            PASSWORD,
            "display_name",
            "Test Student");

    assertThat(send(HttpMethod.POST, "/internal/learner-accounts", admin, account)).hasStatus(403);
    assertThat(send(HttpMethod.POST, "/internal/learner-accounts", null, account)).hasStatus(401);
  }

  @Test
  void aServiceNeedsItsOwnSecret() {
    assertThat(serviceToken("classroom-service", "wrong")).hasStatus(401);
    assertThat(serviceToken("unknown-service", SERVICE_SECRET)).hasStatus(401);
    assertThat(serviceToken("ai-service", "")).hasStatus(401); // no secret was set for it
  }

  private MvcTestResult serviceToken(String service, String secret) {
    return send(
        HttpMethod.POST,
        "/internal/service-tokens",
        null,
        Map.of("service", service, "secret", secret));
  }

  private String createTeacher() {
    var user =
        Map.of("email", email, "password", PASSWORD, "display_name", "Test", "role", "TEACHER");
    MvcTestResult created = send(HttpMethod.POST, "/api/v1/users", admin, user);
    assertThat(created).hasStatus(201);
    return body(created).get("id").asString();
  }

  private MvcTestResult register(String address, String code) {
    var registration = new HashMap<String, Object>();
    registration.put("email", address);
    registration.put("password", PASSWORD);
    registration.put("display_name", "Test Teacher");
    if (code != null) {
      registration.put("invite_code", code);
    }
    return send(HttpMethod.POST, "/api/v1/auth/register", null, registration);
  }

  private MvcTestResult login(String address, String password) {
    return send(
        HttpMethod.POST,
        "/api/v1/auth/login",
        null,
        Map.of("email", address, "password", password));
  }

  private MvcTestResult me(String token) {
    return send(HttpMethod.GET, "/api/v1/auth/me", token, null);
  }

  private MvcTestResult send(HttpMethod method, String path, String token, Object content) {
    var request = mvc.method(method).uri(path);
    if (token != null) {
      request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }
    if (content != null) {
      request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(content));
    }
    return request.exchange();
  }

  private JsonNode body(MvcTestResult result) {
    return json.readTree(result.getResponse().getContentAsByteArray());
  }

  private static String tokenOf(MvcTestResult result) {
    return result.getResponse().getCookie("POLSPEAK_SESSION").getValue();
  }
}
