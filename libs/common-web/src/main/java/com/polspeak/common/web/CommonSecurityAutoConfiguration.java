package com.polspeak.common.web;

import com.nimbusds.jose.jwk.source.JWKSourceBuilder;
import com.nimbusds.jose.proc.SecurityContext;
import java.net.MalformedURLException;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import tools.jackson.databind.json.JsonMapper;

/** Checks the bearer token of every request and takes the identity only from it. */
@AutoConfiguration(before = ServletWebSecurityAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(SecurityProperties.class)
@EnableMethodSecurity
public class CommonSecurityAutoConfiguration {

  /**
   * Keeps the public key, so that people who are signed in can go on working while user-service is
   * down.
   */
  @Bean
  @ConditionalOnMissingBean
  JwtDecoder jwtDecoder(SecurityProperties properties) throws MalformedURLException {
    if (properties.jwksUri() == null) {
      throw new IllegalStateException("polspeak.security.jwks-uri is not set");
    }
    var keys =
        JWKSourceBuilder.<SecurityContext>create(properties.jwksUri().toURL())
            .outageTolerant(Duration.ofDays(7).toMillis())
            .build();
    return NimbusJwtDecoder.withJwkSource(keys).build();
  }

  @Bean
  @ConditionalOnMissingBean
  SecurityFilterChain apiSecurity(
      HttpSecurity http, SecurityProperties properties, JsonMapper json) {
    AuthenticationEntryPoint unauthorized =
        (_, response, _) -> {
          response.setStatus(HttpStatus.UNAUTHORIZED.value());
          response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
          json.writeValue(
              response.getOutputStream(),
              ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Please sign in."));
        };
    AccessDeniedHandler forbidden =
        (_, response, _) -> {
          response.setStatus(HttpStatus.FORBIDDEN.value());
          response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
          json.writeValue(
              response.getOutputStream(),
              ProblemDetail.forStatusAndDetail(
                  HttpStatus.FORBIDDEN, "You do not have permission to do this."));
        };
    return http
        // The token travels in a header, which another site cannot add. The gateway, which reads
        // it from a cookie, checks the CSRF token.
        .csrf(AbstractHttpConfigurer::disable)
        // The pages of PolSpeak show PDF files in a frame; other sites may not.
        .headers(headers -> headers.frameOptions(FrameOptionsConfig::sameOrigin))
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(requests ->
            requests
                .requestMatchers("/actuator/health/**", "/error")
                .permitAll()
                .requestMatchers(properties.publicPaths().toArray(String[]::new))
                .permitAll()
                .anyRequest()
                .authenticated())
        .oauth2ResourceServer(server ->
            server
                .authenticationEntryPoint(unauthorized)
                .accessDeniedHandler(forbidden)
                .jwt(jwt -> jwt.jwtAuthenticationConverter(roleConverter())))
        .exceptionHandling(
            errors -> errors.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
        .build();
  }

  private static JwtAuthenticationConverter roleConverter() {
    var converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(
        jwt -> List.of(new SimpleGrantedAuthority("ROLE_" + jwt.getClaimAsString("role"))));
    return converter;
  }
}
