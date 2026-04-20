package ru.school21.photogram.gateway.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.school21.photogram.gateway.client.UsersClient;
import ru.school21.photogram.gateway.dto.AuthorizationResponse;

/**
 * Resolves current authorized user id.
 *
 * <p>Flow: validate incoming auth context in users service ({@code GET /authorization}), then take
 * user id from {@code user-id} cookie. If that cookie is absent, fallback to token lookup
 * (Authorization header or auth cookie) in local token map populated during login.
 */
@Service
public class AuthContextService {
  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final String BEARER_PREFIX = "Bearer ";

  private final UsersClient usersClient;
  private final String authCookieName;
  private final String userIdCookieName;
  private final Map<String, UUID> tokenToUserId = new ConcurrentHashMap<>();

  /** Creates auth context resolver with cookie names from config. */
  public AuthContextService(
      UsersClient usersClient,
      @Value("${users.auth.cookie-name:auth-token}") String authCookieName,
      @Value("${gateway.auth.user-id-cookie-name:user-id}") String userIdCookieName) {
    this.usersClient = usersClient;
    this.authCookieName = authCookieName;
    this.userIdCookieName = userIdCookieName;
  }

  /** Stores token to user-id mapping returned by login response. */
  public void registerAuthorizedToken(AuthorizationResponse response) {
    if (response != null && response.token() != null && response.userId() != null) {
      tokenToUserId.put(response.token(), response.userId());
    }
  }

  /** Returns authorized user id or throws {@code 401 Unauthorized}. */
  public UUID resolveAuthorizedUserId(HttpServletRequest request) {
    usersClient.checkAuthorization(request);

    return resolveFromUserIdCookie(request)
        .or(
            () ->
                resolveFromToken(request)
                    .flatMap(token -> Optional.ofNullable(tokenToUserId.get(token))))
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Unauthorized"));
  }

  private Optional<UUID> resolveFromUserIdCookie(HttpServletRequest request) {
    Cookie[] cookies = request.getCookies();
    if (cookies == null) {
      return Optional.empty();
    }
    return Arrays.stream(cookies)
        .filter(cookie -> userIdCookieName.equals(cookie.getName()))
        .map(Cookie::getValue)
        .filter(value -> !value.isBlank())
        .findFirst()
        .flatMap(this::parseUuid);
  }

  private Optional<String> resolveFromToken(HttpServletRequest request) {
    Optional<String> fromCookie = resolveTokenFromCookie(request);
    return fromCookie.isPresent() ? fromCookie : resolveTokenFromHeader(request);
  }

  private Optional<String> resolveTokenFromCookie(HttpServletRequest request) {
    Cookie[] cookies = request.getCookies();
    if (cookies == null) {
      return Optional.empty();
    }
    return Arrays.stream(cookies)
        .filter(cookie -> authCookieName.equals(cookie.getName()))
        .map(Cookie::getValue)
        .filter(value -> !value.isBlank())
        .findFirst();
  }

  private Optional<String> resolveTokenFromHeader(HttpServletRequest request) {
    String authorization = request.getHeader(AUTHORIZATION_HEADER);
    if (authorization == null
        || authorization.isBlank()
        || !authorization.startsWith(BEARER_PREFIX)) {
      return Optional.empty();
    }
    String token = authorization.substring(BEARER_PREFIX.length()).trim();
    return token.isBlank() ? Optional.empty() : Optional.of(token);
  }

  private Optional<UUID> parseUuid(String rawValue) {
    try {
      return Optional.of(UUID.fromString(rawValue));
    } catch (IllegalArgumentException exception) {
      return Optional.empty();
    }
  }
}
