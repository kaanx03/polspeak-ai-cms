package com.polspeak.common.web;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The account a service uses to call others.
 *
 * @param name the name of the calling service
 * @param secret its password
 * @param tokenUrl where user-service issues tokens
 */
@ConfigurationProperties("polspeak.service-account")
public record ServiceAccountProperties(String name, String secret, URI tokenUrl) {}
