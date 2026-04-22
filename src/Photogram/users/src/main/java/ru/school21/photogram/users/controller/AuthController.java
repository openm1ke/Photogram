package ru.school21.photogram.users.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.photogram.users.dto.AuthorizationRequest;
import ru.school21.photogram.users.dto.AuthorizationResponse;
import ru.school21.photogram.users.dto.RegistrationRequest;
import ru.school21.photogram.users.dto.UserRegistrationResponse;
import ru.school21.photogram.users.error.UnauthorizedException;
import ru.school21.photogram.users.service.AuthResult;
import ru.school21.photogram.users.service.AuthService;
import ru.school21.photogram.users.util.TokenResolver;

/** Authorization and registration endpoints. */
@RequiredArgsConstructor
@RestController
public class AuthController {
  private final AuthService authService;
  private final TokenResolver tokenResolver;

  @Value("${users.auth.cookie-name:auth-token}")
  private String cookieName;

  /** Registers new user. */
  @PostMapping("/registration")
  public ResponseEntity<UserRegistrationResponse> register(
      @RequestBody @Valid RegistrationRequest request) {
    UserRegistrationResponse response = authService.register(request);
    return ResponseEntity.status(201).body(response);
  }

  /** Authorizes user and returns auth token. */
  @PostMapping("/authorization")
  public ResponseEntity<AuthorizationResponse> authorize(
      @RequestBody @Valid AuthorizationRequest request) {
    AuthResult result = authService.authorize(request.username(), request.password());
    ResponseCookie cookie =
        ResponseCookie.from(cookieName, result.token())
            .httpOnly(true)
            .path("/")
            .sameSite("Lax")
            .build();
    AuthorizationResponse response = new AuthorizationResponse(result.userId(), result.token());
    return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(response);
  }

  /** Validates that token from request is active. */
  @GetMapping("/authorization")
  public ResponseEntity<Void> checkAuthorization(HttpServletRequest request) {
    String token =
        tokenResolver.resolve(request).orElseThrow(() -> new UnauthorizedException("Unauthorized"));
    if (!authService.isAuthorized(token)) {
      throw new UnauthorizedException("Unauthorized");
    }
    return ResponseEntity.ok().build();
  }

  /** Returns current authorized user resolved by token from request. */
  @GetMapping("/authorization/me")
  public AuthorizationResponse getAuthorizedUser(HttpServletRequest request) {
    String token =
        tokenResolver.resolve(request).orElseThrow(() -> new UnauthorizedException("Unauthorized"));
    return new AuthorizationResponse(authService.getAuthorizedUserId(token), token);
  }
}
