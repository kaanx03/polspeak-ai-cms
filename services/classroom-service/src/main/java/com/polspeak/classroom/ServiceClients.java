package com.polspeak.classroom;

import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

/** Turns a client interface generated from an API description into a working client. */
public final class ServiceClients {

  private ServiceClients() {}

  public static <T> T of(RestClient client, String service, Class<T> api) {
    var named = client.mutate().baseUrl("http://" + service).build();
    return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(named))
        .build()
        .createClient(api);
  }
}
