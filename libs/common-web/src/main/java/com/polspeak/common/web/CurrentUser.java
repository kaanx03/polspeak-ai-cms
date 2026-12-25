package com.polspeak.common.web;

import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The person or service behind the current request, taken from the checked token. */
public record CurrentUser(UUID id, String role) {

  public static CurrentUser get() {
    if (SecurityContextHolder.getContext().getAuthentication()
        instanceof JwtAuthenticationToken token) {
      return new CurrentUser(
          UUID.fromString(token.getToken().getSubject()),
          token.getToken().getClaimAsString("role"));
    }
    throw new IllegalStateException("The request is not authenticated");
  }
}
