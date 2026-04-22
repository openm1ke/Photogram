package ru.school21.photogram.gateway.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.school21.photogram.gateway.client.UsersClient;
import ru.school21.photogram.gateway.dto.AuthorizationResponse;

/**
 * Resolves current authorized user id.
 *
 * <p>Flow: resolve current user from users service ({@code GET /authorization/me}). The users
 * service remains the source of truth for token validity and token-to-user mapping.
 */
@Service
public class AuthContextService {
  private final UsersClient usersClient;

  /** Creates auth context resolver backed by users-service authorization API. */
  public AuthContextService(UsersClient usersClient) {
    this.usersClient = usersClient;
  }

  /** Returns authorized user id or throws {@code 401 Unauthorized}. */
  public UUID resolveAuthorizedUserId(HttpServletRequest request) {
    AuthorizationResponse response = usersClient.getAuthorizedUser(request);
    if (response == null || response.userId() == null) {
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized");
    }
    return response.userId();
  }
}
