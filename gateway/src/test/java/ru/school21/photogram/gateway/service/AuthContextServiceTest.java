package ru.school21.photogram.gateway.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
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
    authContextService = new AuthContextService(usersClient);
    request = Mockito.mock(HttpServletRequest.class);
  }

  @Test
  void shouldResolveUserIdFromUsersService() {
    UUID userId = UUID.randomUUID();
    when(usersClient.getAuthorizedUser(request))
        .thenReturn(new AuthorizationResponse(userId, "token"));

    UUID actual = authContextService.resolveAuthorizedUserId(request);

    assertEquals(userId, actual);
    verify(usersClient).getAuthorizedUser(request);
  }

  @Test
  void shouldThrowUnauthorizedWhenUsersServiceReturnsNullBody() {
    when(usersClient.getAuthorizedUser(request)).thenReturn(null);

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> authContextService.resolveAuthorizedUserId(request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("401 UNAUTHORIZED");
  }

  @Test
  void shouldThrowUnauthorizedWhenUsersServiceReturnsNullUserId() {
    when(usersClient.getAuthorizedUser(request))
        .thenReturn(new AuthorizationResponse(null, "token"));

    org.assertj.core.api.Assertions.assertThatThrownBy(
            () -> authContextService.resolveAuthorizedUserId(request))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("401 UNAUTHORIZED");
  }
}
