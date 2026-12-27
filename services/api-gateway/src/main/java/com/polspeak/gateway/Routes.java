package com.polspeak.gateway;

import static org.springframework.cloud.gateway.support.RouteMetadataUtils.RESPONSE_TIMEOUT_ATTR;

import java.net.ConnectException;
import java.util.Map;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

/** Which service answers which address. Services are found by name through the discovery server. */
@Configuration
class Routes {

  /** Addresses that never belong to the frontend, so an unknown one is a plain 404. */
  private static final String[] NOT_THE_FRONTEND = {
    "/api/**", "/ws/**", "/internal/**", "/actuator/**", "/.well-known/**"
  };

  private static final Map<String, String[]> SERVICES =
      Map.of(
          "user-service",
          paths("/auth", "/users", "/invite-codes"),
          "content-service",
          paths("/curriculum", "/lessons", "/media", "/search"),
          "classroom-service",
          paths(
              "/students", "/groups", "/schedule", "/lesson-history", "/homework", "/assignments"),
          "notification-service",
          paths("/messages", "/notifications"),
          "ai-service",
          paths("/ai"));

  /** For answers that wait for the AI provider or for a large file to be stored. */
  private static final int SLOW_ANSWER_MILLIS = 30_000;

  @Bean
  @SuppressWarnings("unchecked") // setExceptions takes an array of a generic type
  RouteLocator services(RouteLocatorBuilder builder, GatewayProperties properties) {
    var routes = builder.routes();
    // Listed first, so that they win over the general route of their service.
    routes
        .route(
            "ai-editor",
            r ->
                r.path("/api/v1/ai/blocks/**", "/api/v1/ai/rewrite/**")
                    .metadata(RESPONSE_TIMEOUT_ATTR, SLOW_ANSWER_MILLIS)
                    .uri("lb://ai-service"))
        .route(
            "uploads",
            r ->
                r.path("/api/v1/media/files")
                    .and()
                    .method(HttpMethod.POST)
                    .metadata(RESPONSE_TIMEOUT_ATTR, SLOW_ANSWER_MILLIS)
                    .uri("lb://content-service"));
    SERVICES.forEach((service, paths) ->
        routes.route(
            service,
            r ->
                r.path(paths)
                    // A copy that has just stopped may still be listed. Reading is safe to
                    // repeat, and the next attempt goes to another copy.
                    .filters(f ->
                        f.retry(retry ->
                            retry
                                .setRetries(2)
                                .setSeries()
                                .setMethods(HttpMethod.GET)
                                .setExceptions(ConnectException.class)))
                    .uri("lb://" + service)));
    return routes
        .route("live", r -> r.path("/ws/**").uri("lb:ws://notification-service"))
        .route(
            "frontend",
            r -> r.path(NOT_THE_FRONTEND).negate().uri(properties.frontendUrl().toString()))
        .build();
  }

  private static String[] paths(String... names) {
    String[] paths = new String[names.length];
    for (int i = 0; i < names.length; i++) {
      paths[i] = "/api/v1" + names[i] + "/**";
    }
    return paths;
  }
}
