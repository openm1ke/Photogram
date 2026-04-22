package ru.school21.photogram.gateway.client;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

/** Copies inbound auth headers for downstream users-service authorization checks. */
@Component
public class AuthHeaderProvider {
  private static final String COOKIE_HEADER = "Cookie";
  private static final String AUTHORIZATION_HEADER = "Authorization";

  /** Builds `Authorization` and `Cookie` headers when they are present in the inbound request. */
  public HttpHeaders fromRequest(HttpServletRequest request) {
    HttpHeaders headers = new HttpHeaders();
    String authorization = request.getHeader(AUTHORIZATION_HEADER);
    if (authorization != null && !authorization.isBlank()) {
      headers.set(AUTHORIZATION_HEADER, authorization);
    }
    String cookie = request.getHeader(COOKIE_HEADER);
    if (cookie != null && !cookie.isBlank()) {
      headers.set(COOKIE_HEADER, cookie);
    }
    return headers;
  }
}
