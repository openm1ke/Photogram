package ru.school21.photogram.users.util;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Resolves auth token from request. */
@Component
public class TokenResolver {
  private final String cookieName;

  /** Creates resolver with configured cookie name. */
  public TokenResolver(@Value("${users.auth.cookie-name:auth-token}") String cookieName) {
    this.cookieName = cookieName;
  }

  /** Extracts auth token from cookie or Authorization header. */
  public Optional<String> resolve(HttpServletRequest request) {
    Optional<String> fromCookie = resolveFromCookie(request);
    if (fromCookie.isPresent()) {
      return fromCookie;
    }
    return resolveFromHeader(request);
  }

  private Optional<String> resolveFromCookie(HttpServletRequest request) {
    Cookie[] cookies = request.getCookies();
    if (cookies == null) {
      return Optional.empty();
    }
    return Arrays.stream(cookies)
        .filter(cookie -> cookieName.equals(cookie.getName()))
        .map(Cookie::getValue)
        .filter(value -> !value.isBlank())
        .findFirst();
  }

  private Optional<String> resolveFromHeader(HttpServletRequest request) {
    String authorization = request.getHeader("Authorization");
    if (authorization == null || authorization.isBlank()) {
      return Optional.empty();
    }
    if (!authorization.startsWith("Bearer ")) {
      return Optional.empty();
    }
    String token = authorization.substring("Bearer ".length()).trim();
    return token.isBlank() ? Optional.empty() : Optional.of(token);
  }
}
