package com.polspeak.classroom;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Where the services that are called directly are found, and how long they may take. */
@ConfigurationProperties("polspeak.services")
public record ServiceAddresses(
    @DefaultValue("http://localhost:8081") URI userUrl,
    @DefaultValue("http://localhost:8082") URI contentUrl,
    @DefaultValue("2s") Duration connectTimeout,
    @DefaultValue("5s") Duration readTimeout) {}
