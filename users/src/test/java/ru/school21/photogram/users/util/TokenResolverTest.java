package ru.school21.photogram.users.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class TokenResolverTest {
  private final TokenResolver tokenResolver = new TokenResolver("auth-token");

  @Test
  void resolveShouldReturnCookieTokenFirst() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.setCookies(new Cookie("auth-token", "cookie-token"));
    request.addHeader("Authorization", "Bearer header-token");

    String resolved = tokenResolver.resolve(request).orElseThrow();

    assertEquals("cookie-token", resolved, "Resolver should prioritize cookie token");
  }

  @Test
  void resolveShouldReturnBearerTokenWhenCookieMissing() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer header-token");

    String resolved = tokenResolver.resolve(request).orElseThrow();

    assertEquals("header-token", resolved, "Resolver should parse bearer token from header");
  }

  @Test
  void resolveShouldReturnEmptyForInvalidHeader() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Basic abc");

    assertTrue(tokenResolver.resolve(request).isEmpty(), "Invalid auth scheme should be ignored");
  }
}
