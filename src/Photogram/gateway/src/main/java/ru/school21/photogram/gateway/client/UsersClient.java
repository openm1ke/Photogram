package ru.school21.photogram.gateway.client;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.school21.photogram.gateway.dto.AuthorizationRequest;
import ru.school21.photogram.gateway.dto.AuthorizationResponse;
import ru.school21.photogram.gateway.dto.ImageMutationRequest;
import ru.school21.photogram.gateway.dto.RegistrationRequest;
import ru.school21.photogram.gateway.dto.UserCollectionResponse;
import ru.school21.photogram.gateway.dto.UserRegistrationResponse;
import ru.school21.photogram.gateway.dto.UserSummaryResponse;

/** HTTP client for users-service endpoints used by gateway. */
@Component
public class UsersClient {
  private final RestClient usersRestClient;
  private final AuthHeaderProvider authHeaderProvider;

  /** Creates users-service client. */
  public UsersClient(
      @Qualifier("usersRestClient") RestClient usersRestClient,
      AuthHeaderProvider authHeaderProvider) {
    this.usersRestClient = usersRestClient;
    this.authHeaderProvider = authHeaderProvider;
  }

  /** Calls users-service {@code POST /registration}. */
  public UserRegistrationResponse register(RegistrationRequest request) {
    return usersRestClient
        .post()
        .uri("/registration")
        .body(request)
        .retrieve()
        .body(UserRegistrationResponse.class);
  }

  /** Calls users-service {@code POST /authorization} and keeps response headers/cookies. */
  public ResponseEntity<AuthorizationResponse> authorize(AuthorizationRequest request) {
    return usersRestClient
        .post()
        .uri("/authorization")
        .body(request)
        .retrieve()
        .toEntity(AuthorizationResponse.class);
  }

  /** Validates current auth context via users-service {@code GET /authorization}. */
  public void checkAuthorization(HttpServletRequest request) {
    usersRestClient
        .get()
        .uri("/authorization")
        .headers(headers -> headers.addAll(authHeaderProvider.fromRequest(request)))
        .retrieve()
        .toBodilessEntity();
  }

  /** Returns current authorized user from users-service {@code GET /authorization/me}. */
  public AuthorizationResponse getAuthorizedUser(HttpServletRequest request) {
    return usersRestClient
        .get()
        .uri("/authorization/me")
        .headers(headers -> headers.addAll(authHeaderProvider.fromRequest(request)))
        .retrieve()
        .body(AuthorizationResponse.class);
  }

  /** Calls users-service {@code POST /users/{userId}/collections} with forwarded auth headers. */
  public UserCollectionResponse addImageToCollection(
      UUID userId, String imageId, HttpServletRequest request) {
    return usersRestClient
        .post()
        .uri("/users/{userId}/collections", userId)
        .headers(headers -> headers.addAll(authHeaderProvider.fromRequest(request)))
        .body(new ImageMutationRequest(imageId))
        .retrieve()
        .body(UserCollectionResponse.class);
  }

  /** Calls users-service {@code DELETE /users/{userId}/collections} with forwarded auth headers. */
  public UserCollectionResponse removeImageFromCollection(
      UUID userId, String imageId, HttpServletRequest request) {
    return usersRestClient
        .method(HttpMethod.DELETE)
        .uri("/users/{userId}/collections", userId)
        .headers(headers -> headers.addAll(authHeaderProvider.fromRequest(request)))
        .body(new ImageMutationRequest(imageId))
        .retrieve()
        .body(UserCollectionResponse.class);
  }

  /** Calls users-service {@code GET /users/{userId}/collections}. */
  public UserCollectionResponse getUserCollection(UUID userId) {
    return usersRestClient
        .get()
        .uri("/users/{userId}/collections", userId)
        .retrieve()
        .body(UserCollectionResponse.class);
  }

  /** Calls users-service {@code GET /users} with paging params. */
  public List<UserSummaryResponse> getUsers(int limit, int skip) {
    return usersRestClient
        .get()
        .uri("/users?limit={limit}&skip={skip}", limit, skip)
        .retrieve()
        .body(new ParameterizedTypeReference<>() {});
  }

  /** Calls users-service {@code GET /healthcheck}. */
  public void healthcheck() {
    usersRestClient.get().uri("/healthcheck").retrieve().toBodilessEntity();
  }
}
