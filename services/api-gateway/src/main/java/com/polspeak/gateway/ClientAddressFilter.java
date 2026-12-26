package com.polspeak.gateway;

import org.springframework.cloud.gateway.filter.headers.HttpHeadersFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

/**
 * Tells the services the address of the browser. Spring Cloud Gateway has removed any forwarded
 * header by then, so a browser cannot invent an address.
 */
@Component
class ClientAddressFilter implements HttpHeadersFilter, Ordered {

  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }

  @Override
  public HttpHeaders filter(HttpHeaders input, ServerWebExchange exchange) {
    var headers = new HttpHeaders();
    headers.putAll(input);
    headers.set("X-Forwarded-For", RequestLimitFilter.address(exchange));
    return headers;
  }
}
