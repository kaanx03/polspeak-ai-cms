package com.polspeak.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/** Shows which copy of a service answered. */
class InstanceIdFilter extends OncePerRequestFilter {

  static final String HEADER = "X-Instance-Id";

  private final String instanceId;

  InstanceIdFilter(String instanceId) {
    this.instanceId = instanceId;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    response.setHeader(HEADER, instanceId);
    chain.doFilter(request, response);
  }
}
