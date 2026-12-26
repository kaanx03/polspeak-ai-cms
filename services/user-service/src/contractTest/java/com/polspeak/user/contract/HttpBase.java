package com.polspeak.user.contract;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.polspeak.user.account.UserRepository;
import com.polspeak.user.account.UserRole;
import com.polspeak.user.account.UserService;
import com.polspeak.user.account.UserStatus;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Answers the requests in contracts/http, sent by a service account. */
@SpringBootTest(properties = "polspeak.service-accounts.classroom-service=contract-secret")
@ActiveProfiles("lab")
public abstract class HttpBase {

  @Autowired private WebApplicationContext context;
  @Autowired private UserService users;
  @Autowired private UserRepository accounts;

  @MockitoBean private JwtDecoder tokens;

  @BeforeEach
  void prepare() {
    when(tokens.decode(anyString()))
        .thenReturn(
            Jwt.withTokenValue("service")
                .header("alg", "none")
                .subject("classroom-service")
                .claim("role", "SERVICE")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build());
    if (!accounts.existsByEmail("used@example.org")) {
      users.create(
          "used@example.org", "an invented password", "Test", UserRole.TEACHER, UserStatus.ACTIVE);
    }
    RestAssuredMockMvc.mockMvc(
        MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build());
  }
}
