package com.polspeak.common.web;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Active in services that have an account of their own. */
@AutoConfiguration
@ConditionalOnProperty("polspeak.service-account.name")
@EnableConfigurationProperties(ServiceAccountProperties.class)
public class ServiceAccountAutoConfiguration {

  private static final Duration TIMEOUT = Duration.ofSeconds(2);

  @Bean
  ServiceTokens serviceTokens(
      ObjectProvider<RestClient.Builder> builders, ServiceAccountProperties account, Clock clock) {
    var requests =
        new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(TIMEOUT).build());
    requests.setReadTimeout(TIMEOUT);
    RestClient client =
        builders.getIfAvailable(RestClient::builder).clone().requestFactory(requests).build();
    return new ServiceTokens(client, account, clock);
  }
}
