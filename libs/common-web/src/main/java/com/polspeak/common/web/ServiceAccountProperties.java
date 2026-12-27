package com.polspeak.common.web;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * The account a service uses to call others, and how patient it is with them.
 *
 * @param name the name of the calling service
 * @param secret its password
 * @param tokenUrl where user-service issues tokens
 * @param pause how long a service that keeps failing is not called
 */
@ConfigurationProperties("polspeak.service-account")
public record ServiceAccountProperties(
    String name,
    String secret,
    @DefaultValue("http://user-service/internal/service-tokens") URI tokenUrl,
    @DefaultValue("1s") Duration connectTimeout,
    @DefaultValue("1800ms") Duration readTimeout,
    @DefaultValue("10s") Duration pause) {}
