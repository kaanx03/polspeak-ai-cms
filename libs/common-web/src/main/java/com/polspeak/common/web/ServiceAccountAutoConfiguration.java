package com.polspeak.common.web;

import io.micrometer.observation.ObservationRegistry;
import java.net.http.HttpClient;
import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Active in services that have an account of their own. */
@AutoConfiguration(
    afterName =
        "org.springframework.cloud.loadbalancer.config.BlockingLoadBalancerClientAutoConfiguration")
@ConditionalOnProperty("polspeak.service-account.name")
@EnableConfigurationProperties(ServiceAccountProperties.class)
public class ServiceAccountAutoConfiguration {

  @Bean
  ServiceTokens serviceTokens(
      LoadBalancerClient copies,
      ServiceAccountProperties account,
      Clock clock,
      ObjectProvider<ObservationRegistry> observations) {
    return new ServiceTokens(client(copies, account, observations).build(), account, clock);
  }

  @Bean
  ServiceCalls serviceCalls(
      LoadBalancerClient copies,
      ServiceAccountProperties account,
      ServiceTokens tokens,
      ObjectProvider<ObservationRegistry> observations) {
    var client =
        client(copies, account, observations)
            .requestInterceptors(steps ->
                steps.addFirst((request, body, next) -> {
                  request.getHeaders().set(HttpHeaders.AUTHORIZATION, tokens.bearer());
                  return next.execute(request, body);
                }))
            .build();
    return new ServiceCalls(client, account.pause());
  }

  /** The host of an address is the name of a service; one of its running copies is chosen. */
  private static RestClient.Builder client(
      LoadBalancerClient copies,
      ServiceAccountProperties account,
      ObjectProvider<ObservationRegistry> observations) {
    var requests =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(account.connectTimeout())
                .build());
    requests.setReadTimeout(account.readTimeout());
    return RestClient.builder()
        // Calls appear in traces, and the called service continues the trace.
        .observationRegistry(observations.getIfAvailable(() -> ObservationRegistry.NOOP))
        .requestFactory(requests)
        .requestInterceptor(new LoadBalancerInterceptor(copies));
  }
}
