package com.polspeak.content.contract;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.polspeak.common.web.CommonSecurityAutoConfiguration;
import com.polspeak.common.web.CommonWebAutoConfiguration;
import com.polspeak.common.web.ProblemException;
import com.polspeak.content.api.InternalApiController;
import com.polspeak.content.api.InternalApiDelegate;
import com.polspeak.content.curriculum.application.GetTopicUseCase;
import com.polspeak.content.curriculum.application.TopicSnapshot;
import com.polspeak.content.curriculum.domain.CefrLevel;
import com.polspeak.content.curriculum.domain.TopicCategory;
import com.polspeak.content.lesson.application.GetLessonSummaryUseCase;
import com.polspeak.content.lesson.application.LessonSnapshot;
import com.polspeak.content.lesson.domain.LessonOrigin;
import com.polspeak.content.lesson.domain.LessonStatus;
import com.polspeak.content.lesson.domain.module.TextModule;
import com.polspeak.content.search.application.FindRelatedLessonsUseCase;
import com.polspeak.content.search.application.RelatedLesson;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.ComponentScan.Filter;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Answers the requests in contracts/http, sent by a service account, without a database. */
@WebMvcTest(InternalApiController.class)
@Import(HttpBase.Controller.class)
@EnableWebSecurity
@ImportAutoConfiguration({
  AopAutoConfiguration.class,
  CommonWebAutoConfiguration.class,
  CommonSecurityAutoConfiguration.class
})
public abstract class HttpBase {

  private static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-000000000001");
  private static final UUID LESSON = UUID.fromString("7a0f5a3e-2f0b-4c43-8a0e-5b6c7d8e9f01");
  private static final UUID TOPIC = UUID.fromString("1c2d3e4f-5a6b-4c7d-8e9f-0a1b2c3d4e5f");
  private static final Instant TIME = Instant.parse("2026-01-15T10:00:00Z");

  /** Loads the delegate of the one controller that answers other services. */
  @TestConfiguration(proxyBeanMethods = false)
  @ComponentScan(
      basePackages = "com.polspeak.content.lesson.api",
      useDefaultFilters = false,
      includeFilters =
          @Filter(type = FilterType.ASSIGNABLE_TYPE, classes = InternalApiDelegate.class))
  static class Controller {}

  @Autowired private WebApplicationContext context;

  @MockitoBean private JwtDecoder tokens;
  @MockitoBean private GetLessonSummaryUseCase lessons;
  @MockitoBean private GetTopicUseCase topics;
  @MockitoBean private FindRelatedLessonsUseCase related;

  @BeforeEach
  void prepare() {
    when(tokens.decode(anyString()))
        .thenReturn(
            Jwt.withTokenValue("service")
                .header("alg", "none")
                .subject("test")
                .claim("role", "SERVICE")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build());
    var unknown = new ProblemException(HttpStatus.NOT_FOUND, "This does not exist.");
    when(lessons.get(any(), any())).thenThrow(unknown);
    when(topics.get(any(), any())).thenThrow(unknown);
    var lesson =
        new LessonSnapshot(
            LESSON,
            OWNER,
            CefrLevel.B1,
            "Past simple",
            "",
            null,
            LessonStatus.PUBLISHED,
            LessonOrigin.MANUAL,
            0,
            List.of(new TextModule("1", "Last summer we travelled to the sea.", null)),
            0,
            TIME,
            TIME);
    doReturn(lesson).when(lessons).get(OWNER, LESSON);
    when(related.similar(eq(OWNER), eq("Past simple"), anyInt()))
        .thenReturn(List.of(new RelatedLesson(lesson, 1.5)));
    when(related.duplicates(OWNER, "Past simple"))
        .thenReturn(List.of(new RelatedLesson(lesson, 0.75)));
    doReturn(
            new TopicSnapshot(
                TOPIC,
                OWNER,
                CefrLevel.B1,
                TopicCategory.GRAMMAR,
                "Past simple",
                "Regular and irregular verbs",
                0,
                Set.of(),
                TIME,
                TIME))
        .when(topics)
        .get(OWNER, TOPIC);
    RestAssuredMockMvc.mockMvc(
        MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build());
  }
}
