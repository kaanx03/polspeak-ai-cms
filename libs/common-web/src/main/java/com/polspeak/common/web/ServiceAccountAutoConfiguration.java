package com.polspeak.common.web;

import java.net.http.HttpClient;
import java.time.Clock;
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
      LoadBalancerClient copies, ServiceAccountProperties account, Clock clock) {
    return new ServiceTokens(client(copies, account).build(), account, clock);
  }

  @Bean
  ServiceCalls serviceCalls(
      LoadBalancerClient copies, ServiceAccountProperties account, ServiceTokens tokens) {
    var client =
        client(copies, account)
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
      LoadBalancerClient copies, ServiceAccountProperties account) {
    var requests =
        new JdkClientHttpRequestFactory(
            HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(account.connectTimeout())
                .build());
    requests.setReadTimeout(account.readTimeout());
    return RestClient.builder()
        .requestFactory(requests)
        .requestInterceptor(new LoadBalancerInterceptor(copies));
  }
}
