package ru.school21.photogram.frontend.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;
import ru.school21.photogram.frontend.gateway.GatewayApi;
import ru.school21.photogram.frontend.gateway.dto.AuthorizationRequest;
import ru.school21.photogram.frontend.gateway.dto.AuthorizationResponse;
import ru.school21.photogram.frontend.gateway.dto.CommentGatewayCreateRequest;
import ru.school21.photogram.frontend.gateway.dto.CommentResponse;
import ru.school21.photogram.frontend.gateway.dto.ImageMutationRequest;
import ru.school21.photogram.frontend.gateway.dto.ImageResponse;
import ru.school21.photogram.frontend.gateway.dto.RegistrationRequest;
import ru.school21.photogram.frontend.gateway.dto.UserSummaryResponse;
import ru.school21.photogram.frontend.service.FrontendImageUploadService;

/** SSR pages and form handlers for frontend module. */
@Controller
public class FrontendWebController {
  private static final Logger LOGGER = LoggerFactory.getLogger(FrontendWebController.class);
  private static final String HOME_PAGE = "/";
  private static final String USERS_PAGE = "/users";
  private static final String REDIRECT_PREFIX = "redirect:";
  private static final String QUERY_ERROR_LOGIN = "?error=login_failed";
  private static final String QUERY_ERROR_REGISTER = "?error=registration_failed";
  private static final String QUERY_SUCCESS_REGISTER = "?success=registered";
  private static final String QUERY_ERROR_IMAGE_ADD = "?error=image_add_failed";
  private static final String QUERY_ERROR_IMAGE_INVALID = "?error=image_invalid";
  private static final String QUERY_ERROR_IMAGE_AUTH = "?error=image_auth_failed";
  private static final String QUERY_ERROR_IMAGE_UPSTREAM = "?error=image_upstream_failed";
  private static final String QUERY_ERROR_IMAGE_DELETE = "?error=image_delete_failed";
  private static final String QUERY_ERROR_COMMENT_ADD = "?error=comment_add_failed";
  private static final String QUERY_ERROR_COMMENT_DELETE = "?error=comment_delete_failed";
  private static final String QUERY_SUCCESS_IMAGE_ADD = "?success=image_added";
  private static final String QUERY_SUCCESS_IMAGE_DELETE = "?success=image_deleted";
  private static final String QUERY_SUCCESS_COMMENT_ADD = "?success=comment_added";
  private static final String QUERY_SUCCESS_COMMENT_DELETE = "?success=comment_deleted";
  private static final String QUERY_ERROR_COLLECTION = "?error=collection_unavailable";
  private static final String QUERY_ERROR_IMAGE = "?error=image_unavailable";
  private static final int HTTP_UNAUTHORIZED = 401;
  private static final int HTTP_FORBIDDEN = 403;
  private static final int HTTP_SERVER_ERROR = 500;
  private static final int DEFAULT_USERS_LOOKUP_LIMIT = 1000;
  private static final int MAX_ERROR_LENGTH = 220;
  private static final Pattern MESSAGE_FIELD_PATTERN =
      Pattern.compile("\"message\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");

  private final GatewayApi gatewayApi;
  private final FrontendImageUploadService imageUploadService;

  @Value("${frontend.auth.cookie-name:auth-token}")
  private String authCookieName;

  @Value("${frontend.auth.user-id-cookie-name:user-id}")
  private String userIdCookieName;

  @Value("${frontend.auth.username-cookie-name:username}")
  private String usernameCookieName;

  @Value("${frontend.user-lookup.limit:1000}")
  private int usersLookupLimit;

  /** Creates web controller with typed gateway client. */
  public FrontendWebController(
      GatewayApi gatewayApi, FrontendImageUploadService imageUploadService) {
    this.gatewayApi = gatewayApi;
    this.imageUploadService = imageUploadService;
  }

  /** Renders main page with login/register panel and users preview. */
  @GetMapping("/")
  public String home(
      @RequestParam(required = false) String error,
      @RequestParam(required = false) String success,
      HttpServletRequest request,
      Model model) {
    UUID currentUserId = resolveCurrentUserId(request);
    List<UserSummaryResponse> previewUsers;
    String pageError = error;
    try {
      previewUsers = gatewayApi.getUsers(6, 0);
    } catch (RestClientException exception) {
      previewUsers = List.of();
      if (pageError == null || pageError.isBlank()) {
        pageError = "Gateway temporarily unavailable";
      }
    }
    populateAuthModel(model, request, currentUserId, pageError, success);
    model.addAttribute("previewUsers", previewUsers);
    return "home";
  }

  /** Renders users list page. */
  @GetMapping("/users")
  public String users(
      @RequestParam(defaultValue = "10") int limit,
      @RequestParam(defaultValue = "0") int skip,
      @RequestParam(required = false) String error,
      @RequestParam(required = false) String success,
      HttpServletRequest request,
      Model model) {
    UUID currentUserId = resolveCurrentUserId(request);
    List<UserSummaryResponse> users;
    String pageError = error;
    try {
      users = gatewayApi.getUsers(limit, skip);
    } catch (RestClientException exception) {
      users = List.of();
      if (pageError == null || pageError.isBlank()) {
        pageError = "Users list unavailable";
      }
    }
    populateAuthModel(model, request, currentUserId, pageError, success);
    model.addAttribute("users", users);
    model.addAttribute("limit", limit);
    model.addAttribute("skip", skip);
    return "users";
  }

  /** Renders selected user collection page. */
  @GetMapping("/users/{userId}/collection")
  public String collection(
      @PathVariable("userId") UUID userId,
      @RequestParam(required = false) String error,
      @RequestParam(required = false) String success,
      HttpServletRequest request,
      Model model) {
    UUID currentUserId = resolveCurrentUserId(request);
    try {
      var collection = gatewayApi.getUserCollection(userId);
      final List<ImageResponse> images =
          collection.imageIds().stream()
              .map(this::safeGetImage)
              .filter(image -> image != null)
              .toList();
      populateAuthModel(model, request, currentUserId, error, success);
      model.addAttribute("ownerUserId", userId);
      model.addAttribute("collection", collection);
      model.addAttribute("images", images);
      model.addAttribute("ownCollection", currentUserId != null && currentUserId.equals(userId));
      return "collection";
    } catch (RestClientException exception) {
      return redirectTo(USERS_PAGE) + QUERY_ERROR_COLLECTION;
    }
  }

  /** Renders image page with comments. */
  @GetMapping("/images/{imageId}")
  public String image(
      @PathVariable("imageId") String imageId,
      @RequestParam(required = false) String error,
      @RequestParam(required = false) String success,
      HttpServletRequest request,
      Model model) {
    UUID currentUserId = resolveCurrentUserId(request);
    try {
      ImageResponse image = gatewayApi.getImage(imageId);
      List<CommentResponse> comments = gatewayApi.getComments(imageId);
      populateAuthModel(model, request, currentUserId, error, success);
      model.addAttribute("commentUsernames", resolveCommentUsernames(comments));
      model.addAttribute("image", image);
      model.addAttribute("comments", comments);
      return "image";
    } catch (RestClientException exception) {
      return redirectTo(USERS_PAGE) + QUERY_ERROR_IMAGE;
    }
  }

  /** Handles login form and forwards Set-Cookie headers from gateway. */
  @PostMapping("/auth/login")
  public String login(
      @RequestParam String username,
      @RequestParam String password,
      @RequestParam(required = false) String next,
      HttpServletResponse response) {
    try {
      ResponseEntity<AuthorizationResponse> authResponse =
          gatewayApi.authorize(new AuthorizationRequest(username, password));
      for (String cookie :
          authResponse.getHeaders().getOrDefault(HttpHeaders.SET_COOKIE, List.of())) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie);
      }
      response.addHeader(HttpHeaders.SET_COOKIE, createUsernameCookie(username));
      return redirectTo(resolveRedirectTarget(next, HOME_PAGE));
    } catch (RestClientResponseException exception) {
      String message = extractApiErrorMessage(exception, "Login failed");
      return redirectWithMessage(resolveRedirectTarget(next, HOME_PAGE), "error", message);
    } catch (RestClientException exception) {
      return redirectTo(resolveRedirectTarget(next, HOME_PAGE)) + QUERY_ERROR_LOGIN;
    }
  }

  /** Handles registration form. */
  @PostMapping("/auth/register")
  public String register(
      @RequestParam String username,
      @RequestParam String password,
      @RequestParam(required = false) String next) {
    try {
      gatewayApi.register(new RegistrationRequest(username, password));
      return redirectTo(resolveRedirectTarget(next, HOME_PAGE)) + QUERY_SUCCESS_REGISTER;
    } catch (RestClientResponseException exception) {
      String message = extractApiErrorMessage(exception, "Registration failed");
      return redirectWithMessage(resolveRedirectTarget(next, HOME_PAGE), "error", message);
    } catch (RestClientException exception) {
      return redirectTo(resolveRedirectTarget(next, HOME_PAGE)) + QUERY_ERROR_REGISTER;
    }
  }

  /** Clears auth cookies in browser. */
  @PostMapping("/auth/logout")
  public String logout(@RequestParam(required = false) String next, HttpServletResponse response) {
    clearAuthCookies(response);
    return redirectTo(resolveRedirectTarget(next, HOME_PAGE));
  }

  /** Uploads image to current user collection. */
  @PostMapping("/me/images")
  public String addImage(
      @RequestParam("imageFile") MultipartFile imageFile,
      @RequestParam(required = false) String next,
      HttpServletRequest request,
      HttpServletResponse response) {
    try {
      imageUploadService.uploadToMyCollection(
          imageFile,
          request.getHeader(HttpHeaders.COOKIE),
          request.getHeader(HttpHeaders.AUTHORIZATION));
      return redirectTo(resolveRedirectTarget(next, USERS_PAGE)) + QUERY_SUCCESS_IMAGE_ADD;
    } catch (IllegalArgumentException exception) {
      return redirectTo(resolveRedirectTarget(next, USERS_PAGE)) + QUERY_ERROR_IMAGE_INVALID;
    } catch (RestClientResponseException exception) {
      if (LOGGER.isWarnEnabled()) {
        LOGGER.warn(
            "Image upload failed: status={}, body={}",
            exception.getStatusCode(),
            trimForLog(exception.getResponseBodyAsString()));
      }
      if (isAuthFailure(exception)) {
        clearAuthCookies(response);
      }
      return redirectTo(resolveRedirectTarget(next, USERS_PAGE))
          + resolveImageUploadError(exception);
    } catch (RestClientException exception) {
      LOGGER.warn("Image upload failed due to client error", exception);
      return redirectTo(resolveRedirectTarget(next, USERS_PAGE)) + QUERY_ERROR_IMAGE_ADD;
    }
  }

  /** Deletes image from current user collection. */
  @PostMapping("/me/images/delete")
  public String deleteImage(
      @RequestParam String imageId,
      @RequestParam(required = false) String next,
      HttpServletRequest request) {
    try {
      gatewayApi.removeFromMyCollection(
          request.getHeader(HttpHeaders.COOKIE),
          request.getHeader(HttpHeaders.AUTHORIZATION),
          new ImageMutationRequest(imageId));
      return redirectTo(resolveRedirectTarget(next, USERS_PAGE)) + QUERY_SUCCESS_IMAGE_DELETE;
    } catch (RestClientException exception) {
      return redirectTo(resolveRedirectTarget(next, USERS_PAGE)) + QUERY_ERROR_IMAGE_DELETE;
    }
  }

  /** Adds comment for current user. */
  @PostMapping("/images/{imageId}/comments")
  public String addComment(
      @PathVariable("imageId") String imageId,
      @RequestParam String commentText,
      @RequestParam(required = false) String next,
      HttpServletRequest request) {
    try {
      gatewayApi.addComment(
          imageId,
          request.getHeader(HttpHeaders.COOKIE),
          request.getHeader(HttpHeaders.AUTHORIZATION),
          new CommentGatewayCreateRequest(commentText));
      return redirectTo(resolveRedirectTarget(next, imagePath(imageId)))
          + QUERY_SUCCESS_COMMENT_ADD;
    } catch (RestClientException exception) {
      return redirectTo(resolveRedirectTarget(next, imagePath(imageId))) + QUERY_ERROR_COMMENT_ADD;
    }
  }

  /** Deletes own comment. */
  @PostMapping("/images/{imageId}/comments/{commentId}/delete")
  public String deleteComment(
      @PathVariable("imageId") String imageId,
      @PathVariable("commentId") UUID commentId,
      @RequestParam(required = false) String next,
      HttpServletRequest request) {
    try {
      gatewayApi.deleteComment(
          imageId,
          commentId,
          request.getHeader(HttpHeaders.COOKIE),
          request.getHeader(HttpHeaders.AUTHORIZATION));
      return redirectTo(resolveRedirectTarget(next, imagePath(imageId)))
          + QUERY_SUCCESS_COMMENT_DELETE;
    } catch (RestClientException exception) {
      return redirectTo(resolveRedirectTarget(next, imagePath(imageId)))
          + QUERY_ERROR_COMMENT_DELETE;
    }
  }

  private ImageResponse safeGetImage(String imageId) {
    try {
      return gatewayApi.getImage(imageId);
    } catch (RestClientException exception) {
      return null;
    }
  }

  private void populateAuthModel(
      Model model, HttpServletRequest request, UUID currentUserId, String error, String success) {
    String currentUsername = resolveCurrentUsername(request);
    model.addAttribute("currentUserId", currentUserId);
    model.addAttribute("currentUsername", currentUsername);
    model.addAttribute("isAuthorized", currentUserId != null);
    model.addAttribute("error", error);
    model.addAttribute("success", success);
  }

  private UUID resolveCurrentUserId(HttpServletRequest request) {
    boolean hasAuthCookie = readCookie(request, authCookieName).isPresent();
    if (!hasAuthCookie) {
      return null;
    }
    return readCookie(request, userIdCookieName).flatMap(this::parseUuid).orElse(null);
  }

  private Optional<String> readCookie(HttpServletRequest request, String name) {
    Cookie[] cookies = request.getCookies();
    if (cookies == null) {
      return Optional.empty();
    }
    return Arrays.stream(cookies)
        .filter(cookie -> name.equals(cookie.getName()))
        .map(Cookie::getValue)
        .filter(value -> !value.isBlank())
        .findFirst();
  }

  private Optional<UUID> parseUuid(String value) {
    try {
      return Optional.of(UUID.fromString(value));
    } catch (IllegalArgumentException exception) {
      return Optional.empty();
    }
  }

  private String resolveRedirectTarget(String next, String fallback) {
    String target = sanitizeNext(next);
    return target == null ? fallback : target;
  }

  private String sanitizeNext(String next) {
    if (next == null || next.isBlank()) {
      return null;
    }
    if (next.startsWith("/") && !next.startsWith("//")) {
      return next;
    }
    try {
      URI uri = new URI(next);
      String path = uri.getPath();
      if (path != null && path.startsWith("/") && !path.startsWith("//")) {
        String query = uri.getQuery();
        return query == null || query.isBlank() ? path : path + "?" + query;
      }
    } catch (URISyntaxException exception) {
      return null;
    }
    return null;
  }

  private String expireCookie(String name) {
    return ResponseCookie.from(name, "")
        .httpOnly(true)
        .path("/")
        .sameSite("Lax")
        .maxAge(0)
        .build()
        .toString();
  }

  private String imagePath(String imageId) {
    return "/images/" + imageId;
  }

  private String resolveCurrentUsername(HttpServletRequest request) {
    boolean hasAuthCookie = readCookie(request, authCookieName).isPresent();
    if (!hasAuthCookie) {
      return null;
    }
    return readCookie(request, usernameCookieName).orElse(null);
  }

  private boolean isAuthFailure(RestClientResponseException exception) {
    int status = exception.getStatusCode().value();
    return status == HTTP_UNAUTHORIZED || status == HTTP_FORBIDDEN;
  }

  private void clearAuthCookies(HttpServletResponse response) {
    response.addHeader(HttpHeaders.SET_COOKIE, expireCookie(authCookieName));
    response.addHeader(HttpHeaders.SET_COOKIE, expireCookie(userIdCookieName));
    response.addHeader(HttpHeaders.SET_COOKIE, expireCookie(usernameCookieName));
  }

  private String createUsernameCookie(String username) {
    return ResponseCookie.from(usernameCookieName, username)
        .httpOnly(true)
        .path("/")
        .sameSite("Lax")
        .build()
        .toString();
  }

  private Map<UUID, String> resolveCommentUsernames(List<CommentResponse> comments) {
    if (comments == null || comments.isEmpty()) {
      return Map.of();
    }
    int limit = usersLookupLimit <= 0 ? DEFAULT_USERS_LOOKUP_LIMIT : usersLookupLimit;
    try {
      List<UserSummaryResponse> users = gatewayApi.getUsers(limit, 0);
      if (users == null || users.isEmpty()) {
        return Map.of();
      }
      return users.stream()
          .collect(
              Collectors.toMap(
                  UserSummaryResponse::userId,
                  UserSummaryResponse::username,
                  (left, right) -> left));
    } catch (RestClientException exception) {
      return Map.of();
    }
  }

  private String resolveImageUploadError(RestClientResponseException exception) {
    int status = exception.getStatusCode().value();
    if (status == HTTP_UNAUTHORIZED || status == HTTP_FORBIDDEN) {
      return QUERY_ERROR_IMAGE_AUTH;
    }
    if (status >= HTTP_SERVER_ERROR) {
      return QUERY_ERROR_IMAGE_UPSTREAM;
    }
    return QUERY_ERROR_IMAGE_ADD;
  }

  private String trimForLog(String value) {
    if (value == null || value.isBlank()) {
      return "";
    }
    return value.length() <= 512 ? value : value.substring(0, 512) + "...";
  }

  private String redirectWithMessage(String path, String key, String message) {
    String safeMessage = sanitizeErrorMessage(message);
    String separator = path.contains("?") ? "&" : "?";
    return redirectTo(path)
        + separator
        + key
        + "="
        + UriUtils.encode(safeMessage, StandardCharsets.UTF_8);
  }

  private String extractApiErrorMessage(
      RestClientResponseException exception, String fallbackMessage) {
    String body = exception.getResponseBodyAsString();
    if (body == null || body.isBlank()) {
      return fallbackMessage;
    }

    String message = extractMessageField(body);
    if (message == null || message.isBlank()) {
      return fallbackMessage;
    }

    String nested = extractMessageField(message);
    return sanitizeErrorMessage(nested == null || nested.isBlank() ? message : nested);
  }

  private String extractMessageField(String rawJson) {
    Matcher matcher = MESSAGE_FIELD_PATTERN.matcher(rawJson);
    if (!matcher.find()) {
      return null;
    }
    String value = matcher.group(1);
    return value.replace("\\\"", "\"").replace("\\\\", "\\");
  }

  private String sanitizeErrorMessage(String rawMessage) {
    if (rawMessage == null || rawMessage.isBlank()) {
      return "Operation failed";
    }
    String normalized = rawMessage.trim();
    if (normalized.length() > MAX_ERROR_LENGTH) {
      return normalized.substring(0, MAX_ERROR_LENGTH) + "...";
    }
    return normalized;
  }

  private String redirectTo(String path) {
    return REDIRECT_PREFIX + path;
  }
}
