package ru.school21.photogram.gateway.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.photogram.gateway.client.UsersClient;
import ru.school21.photogram.gateway.dto.AuthorizationRequest;
import ru.school21.photogram.gateway.dto.AuthorizationResponse;
import ru.school21.photogram.gateway.dto.RegistrationRequest;
import ru.school21.photogram.gateway.dto.UserRegistrationResponse;
import ru.school21.photogram.gateway.service.AuthContextService;

/**
 * Gateway endpoints for registration and login.
 *
 * <p>On login gateway forwards users-service auth cookie and also sets its own httpOnly {@code
 * user-id} cookie used for /users/me operations.
 */
@Validated
@RequiredArgsConstructor
@RestController
public class AuthGatewayController {
  private final UsersClient usersClient;
  private final AuthContextService authContextService;

  @Value("${gateway.auth.user-id-cookie-name:user-id}")
  private String userIdCookieName;

  /** Proxies registration request to users service unchanged. */
  @PostMapping("/registration")
  public ResponseEntity<UserRegistrationResponse> register(
      @RequestBody @Valid RegistrationRequest request) {
    UserRegistrationResponse response = usersClient.register(request);
    return ResponseEntity.status(201).body(response);
  }

  /**
   * Proxies authorization to users service, forwards users-service {@code Set-Cookie}, and appends
   * gateway {@code user-id} cookie.
   */
  @PostMapping("/authorization")
  public ResponseEntity<AuthorizationResponse> authorize(
      @RequestBody @Valid AuthorizationRequest request) {
    ResponseEntity<AuthorizationResponse> downstreamResponse = usersClient.authorize(request);
    AuthorizationResponse body = downstreamResponse.getBody();
    authContextService.registerAuthorizedToken(body);

    ResponseEntity.BodyBuilder responseBuilder =
        ResponseEntity.status(downstreamResponse.getStatusCode());

    for (String setCookie :
        downstreamResponse.getHeaders().getOrDefault(HttpHeaders.SET_COOKIE, java.util.List.of())) {
      responseBuilder.header(HttpHeaders.SET_COOKIE, setCookie);
    }

    if (body != null) {
      ResponseCookie userIdCookie =
          ResponseCookie.from(userIdCookieName, body.userId().toString())
              .httpOnly(true)
              .path("/")
              .sameSite("Lax")
              .build();
      responseBuilder.header(HttpHeaders.SET_COOKIE, userIdCookie.toString());
    }
    return responseBuilder.body(body);
  }
}
