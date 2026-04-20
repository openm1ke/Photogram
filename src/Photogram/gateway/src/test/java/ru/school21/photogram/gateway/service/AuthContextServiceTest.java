package ru.school21.photogram.gateway.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import ru.school21.photogram.gateway.client.UsersClient;
import ru.school21.photogram.gateway.dto.AuthorizationResponse;

@SuppressWarnings("PMD")
class AuthContextServiceTest {
  private UsersClient usersClient;
  private AuthContextService authContextService;
  private HttpServletRequest request;

  @BeforeEach
  void setUp() {
    usersClient = Mockito.mock(UsersClient.class);
    authContextService = new AuthContextService(usersClient, "auth-token", "user-id");
    request = Mockito.mock(HttpServletRequest.class);
  }

  @Test
  void shouldResolveUserIdFromUserIdCookie() {
    UUID userId = UUID.randomUUID();
    when(request.getCookies())
        .thenReturn(
            new Cookie[] {
              new Cookie("auth-token", "token"), new Cookie("user-id", userId.toString())
            });

    UUID actual = authContextService.resolveAuthorizedUserId(request);

    assertEquals(userId, actual);
    verify(usersClient).checkAuthorization(request);
  }

  @Test
  void shouldResolveUserIdFromCachedTokenWhenNoUserCookie() {
    UUID userId = UUID.randomUUID();
    authContextService.registerAuthorizedToken(new AuthorizationResponse(userId, "token"));
    when(request.getCookies()).thenReturn(new Cookie[] {new Cookie("auth-token", "token")});

    UUID actual = authContextService.resolveAuthorizedUserId(request);

    assertEquals(userId, actual);
  }

  @Test
  void shouldResolveUserIdFromBearerTokenHeader() {
    UUID userId = UUID.randomUUID();
    authContextService.registerAuthorizedToken(new AuthorizationResponse(userId, "token"));
    when(request.getCookies()).thenReturn(new Cookie[] {new Cookie("another", "value")});
    when(request.getHeader("Authorization")).thenReturn("Bearer token");

    UUID actual = authContextService.resolveAuthorizedUserId(request);

    assertEquals(userId, actual);
  }

  @Test
  void shouldFallbackToTokenWhenUserIdCookieIsInvalidUuid() {
    UUID userId = UUID.randomUUID();
    authContextService.registerAuthorizedToken(new AuthorizationResponse(userId, "token"));
    when(request.getCookies())
        .thenReturn(
            new Cookie[] {new Cookie("user-id", "not-a-uuid"), new Cookie("auth-token", "token")});

    UUID actual = authContextService.resolveAuthorizedUserId(request);

    assertEquals(userId, actual);
  }

  @Test
  void shouldIgnoreNullAuthorizationResponseOnRegistration() {
    authContextService.registerAuthorizedToken(null);
    when(request.getCookies()).thenReturn(new Cookie[] {new Cookie("auth-token", "token")});

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> authContextService.resolveAuthorizedUserId(request));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
  }

  @Test
  void shouldThrowUnauthorizedWhenCannotResolveUserId() {
    when(request.getCookies()).thenReturn(new Cookie[] {new Cookie("auth-token", "token")});

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () -> authContextService.resolveAuthorizedUserId(request));

    assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
  }
}
