package com.polspeak.common.web;

import java.net.URI;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * How a service checks its callers.
 *
 * @param jwksUri address of the public key of user-service
 * @param publicPaths paths that need no token, besides the health check
 */
@ConfigurationProperties("polspeak.security")
public record SecurityProperties(@Nullable URI jwksUri, @DefaultValue List<String> publicPaths) {}
