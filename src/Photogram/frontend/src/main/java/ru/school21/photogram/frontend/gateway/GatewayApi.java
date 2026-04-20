package ru.school21.photogram.frontend.gateway;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.DeleteExchange;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;
import ru.school21.photogram.frontend.gateway.dto.AuthorizationRequest;
import ru.school21.photogram.frontend.gateway.dto.AuthorizationResponse;
import ru.school21.photogram.frontend.gateway.dto.CommentGatewayCreateRequest;
import ru.school21.photogram.frontend.gateway.dto.CommentResponse;
import ru.school21.photogram.frontend.gateway.dto.ImageBase64Request;
import ru.school21.photogram.frontend.gateway.dto.ImageMutationRequest;
import ru.school21.photogram.frontend.gateway.dto.ImageResponse;
import ru.school21.photogram.frontend.gateway.dto.RegistrationRequest;
import ru.school21.photogram.frontend.gateway.dto.UserCollectionResponse;
import ru.school21.photogram.frontend.gateway.dto.UserRegistrationResponse;
import ru.school21.photogram.frontend.gateway.dto.UserSummaryResponse;

/** Typed HTTP client for gateway API consumed by SSR frontend. */
@HttpExchange(contentType = "application/json", accept = "application/json")
public interface GatewayApi {
  String IMAGE_ID_PARAM = "image_id";
  String COMMENT_ID_PARAM = "comment_id";
  String IMAGE_BY_ID_PATH = "/images/{" + IMAGE_ID_PARAM + "}";
  String COMMENTS_BY_IMAGE_PATH = IMAGE_BY_ID_PATH + "/comments";

  /** Registers a new user in gateway. */
  @PostExchange("/registration")
  UserRegistrationResponse register(@RequestBody RegistrationRequest request);

  /** Authorizes user in gateway and returns response with Set-Cookie headers. */
  @PostExchange("/authorization")
  ResponseEntity<AuthorizationResponse> authorize(@RequestBody AuthorizationRequest request);

  /** Returns paginated users list. */
  @GetExchange("/users")
  List<UserSummaryResponse> getUsers(@RequestParam int limit, @RequestParam int skip);

  /** Returns collection metadata and image ids for selected user. */
  @GetExchange("/users/{user_id}/collections")
  UserCollectionResponse getUserCollection(@PathVariable("user_id") UUID userId);

  /** Returns image by id. */
  @GetExchange(IMAGE_BY_ID_PATH)
  ImageResponse getImage(@PathVariable(IMAGE_ID_PARAM) String imageId);

  /** Returns all comments for image. */
  @GetExchange(COMMENTS_BY_IMAGE_PATH)
  List<CommentResponse> getComments(@PathVariable(IMAGE_ID_PARAM) String imageId);

  /** Adds image to current authorized user collection. */
  @PostExchange("/users/me/collections")
  UserCollectionResponse addToMyCollection(
      @RequestHeader(name = HttpHeaders.COOKIE, required = false) String cookie,
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      @RequestBody ImageBase64Request request);

  /** Removes image from current authorized user collection. */
  @DeleteExchange("/users/me/collections")
  UserCollectionResponse removeFromMyCollection(
      @RequestHeader(name = HttpHeaders.COOKIE, required = false) String cookie,
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      @RequestBody ImageMutationRequest request);

  /** Adds comment to image for current authorized user. */
  @PostExchange(COMMENTS_BY_IMAGE_PATH)
  CommentResponse addComment(
      @PathVariable(IMAGE_ID_PARAM) String imageId,
      @RequestHeader(name = HttpHeaders.COOKIE, required = false) String cookie,
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      @RequestBody CommentGatewayCreateRequest request);

  /** Deletes comment for current authorized user. */
  @DeleteExchange(COMMENTS_BY_IMAGE_PATH + "/{" + COMMENT_ID_PARAM + "}")
  void deleteComment(
      @PathVariable(IMAGE_ID_PARAM) String imageId,
      @PathVariable(COMMENT_ID_PARAM) UUID commentId,
      @RequestHeader(name = HttpHeaders.COOKIE, required = false) String cookie,
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization);
}
