package com.polspeak.gateway;

import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpCookie;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.ServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authorization.ServerAccessDeniedHandler;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.csrf.CookieServerCsrfTokenRepository;
import org.springframework.security.web.server.csrf.CsrfToken;
import org.springframework.security.web.server.csrf.ServerCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher.MatchResult;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import reactor.core.publisher.Mono;

/** Checks the session and the CSRF token before a request is passed on. */
@Configuration
@EnableWebFluxSecurity
class SecurityConfiguration {

  static final String SESSION_COOKIE = "POLSPEAK_SESSION";

  private static final String[] OPEN = {"/api/v1/auth/login", "/api/v1/auth/register"};
  private static final Set<HttpMethod> SAFE =
      Set.of(HttpMethod.GET, HttpMethod.HEAD, HttpMethod.OPTIONS);

  @Bean
  ReactiveJwtDecoder jwtDecoder(GatewayProperties properties, EndedSessions endedSessions) {
    // The public key is kept, so sessions stay valid while user-service is down.
    var signatures =
        NimbusReactiveJwtDecoder.withJwkSetUri(properties.jwksUri().toString()).build();
    return token ->
        signatures
            .decode(token)
            .filterWhen(jwt -> endedSessions.contains(jwt).map(ended -> !ended))
            .switchIfEmpty(Mono.error(() -> new BadJwtException("The session has ended")));
  }

  @Bean
  SecurityWebFilterChain security(ServerHttpSecurity http, Problems problems) {
    ServerAuthenticationEntryPoint unauthorized =
        (exchange, _) -> problems.write(exchange, HttpStatus.UNAUTHORIZED, "Please sign in.");
    ServerAccessDeniedHandler forbidden =
        (exchange, _) ->
            problems.write(
                exchange, HttpStatus.FORBIDDEN, "You do not have permission to do this.");
    var csrfTokens = CookieServerCsrfTokenRepository.withHttpOnlyFalse();
    csrfTokens.setCookieCustomizer(cookie -> cookie.sameSite("Strict"));
    return http.httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
        .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
        .logout(ServerHttpSecurity.LogoutSpec::disable)
        .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
        // The services set their own; the frontend needs to frame known sites.
        .headers(ServerHttpSecurity.HeaderSpec::disable)
        .csrf(csrf ->
            csrf.csrfTokenRepository(csrfTokens)
                .csrfTokenRequestHandler(new ServerCsrfTokenRequestAttributeHandler())
                .requireCsrfProtectionMatcher(exchange ->
                    changesDataWithCookie(exchange.getRequest())
                        ? MatchResult.match()
                        : MatchResult.notMatch())
                .accessDeniedHandler(forbidden))
        .addFilterAfter(offerCsrfToken(), SecurityWebFiltersOrder.CSRF)
        .authorizeExchange(requests ->
            requests
                .pathMatchers(OPEN)
                .permitAll()
                .pathMatchers("/api/**", "/ws/**")
                .authenticated()
                .anyExchange()
                .permitAll())
        .oauth2ResourceServer(server ->
            server
                .bearerTokenConverter(SecurityConfiguration::token)
                .authenticationEntryPoint(unauthorized)
                .accessDeniedHandler(forbidden)
                .jwt(_ -> {}))
        .exceptionHandling(
            errors -> errors.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
        .build();
  }

  /** Another site can make a browser send the cookie, but not a header. */
  private static boolean changesDataWithCookie(ServerHttpRequest request) {
    return !SAFE.contains(request.getMethod())
        && request.getCookies().containsKey(SESSION_COOKIE)
        && !request.getHeaders().containsHeader(HttpHeaders.AUTHORIZATION);
  }

  /** The token of the header, or of the session cookie. */
  private static Mono<Authentication> token(ServerWebExchange exchange) {
    ServerHttpRequest request = exchange.getRequest();
    String path = request.getPath().value();
    // An expired session must not stop anyone from signing in or loading a page.
    boolean needsToken = path.startsWith("/api/") || path.startsWith("/ws");
    if (!needsToken || Set.of(OPEN).contains(path)) {
      return Mono.empty();
    }
    String header = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
    if (header != null) {
      return header.startsWith("Bearer ")
          ? Mono.just(new BearerTokenAuthenticationToken(header.substring(7).strip()))
          : Mono.empty();
    }
    HttpCookie cookie = request.getCookies().getFirst(SESSION_COOKIE);
    return cookie == null || cookie.getValue().isBlank()
        ? Mono.empty()
        : Mono.just(new BearerTokenAuthenticationToken(cookie.getValue()));
  }

  /** Reading the token is what makes Spring Security send the cookie XSRF-TOKEN. */
  private static WebFilter offerCsrfToken() {
    return (exchange, chain) -> {
      Mono<CsrfToken> token =
          exchange.getAttributeOrDefault(CsrfToken.class.getName(), Mono.empty());
      return token.then(chain.filter(exchange));
    };
  }
}
