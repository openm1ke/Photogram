package ru.school21.photogram.frontend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.View;
import org.springframework.web.servlet.ViewResolver;
import org.springframework.web.servlet.view.RedirectView;
import ru.school21.photogram.frontend.gateway.GatewayApi;
import ru.school21.photogram.frontend.gateway.dto.AuthorizationRequest;
import ru.school21.photogram.frontend.gateway.dto.AuthorizationResponse;
import ru.school21.photogram.frontend.gateway.dto.CommentGatewayCreateRequest;
import ru.school21.photogram.frontend.gateway.dto.CommentResponse;
import ru.school21.photogram.frontend.gateway.dto.ImageResponse;
import ru.school21.photogram.frontend.gateway.dto.UserCollectionResponse;
import ru.school21.photogram.frontend.gateway.dto.UserSummaryResponse;
import ru.school21.photogram.frontend.service.FrontendImageUploadService;

@SuppressWarnings("PMD")
class FrontendWebControllerTest {
  private MockMvc mockMvc;
  private GatewayApi gatewayApi;
  private FrontendImageUploadService imageUploadService;

  @BeforeEach
  void setUp() {
    gatewayApi = Mockito.mock(GatewayApi.class);
    imageUploadService = Mockito.mock(FrontendImageUploadService.class);
    FrontendWebController controller =
        new FrontendWebController(gatewayApi, imageUploadService, new ObjectMapper());
    ReflectionTestUtils.setField(controller, "authCookieName", "auth-token");
    ReflectionTestUtils.setField(controller, "userIdCookieName", "user-id");
    ReflectionTestUtils.setField(controller, "usernameCookieName", "username");
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setViewResolvers(new NoOpHtmlViewResolver())
            .build();
  }

  @Test
  void homeShouldRenderForGuest() throws Exception {
    mockMvc
        .perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(view().name("home"))
        .andExpect(model().attribute("isAuthorized", false));
  }

  @Test
  void usersShouldRenderUsersPage() throws Exception {
    when(gatewayApi.getUsers(10, 0))
        .thenReturn(List.of(new UserSummaryResponse(UUID.randomUUID(), "bob", UUID.randomUUID())));

    mockMvc
        .perform(get("/users"))
        .andExpect(status().isOk())
        .andExpect(view().name("users"))
        .andExpect(model().attributeExists("users"));
  }

  @Test
  void usersShouldIgnoreInvalidUserCookie() throws Exception {
    when(gatewayApi.getUsers(10, 0)).thenReturn(List.of());

    mockMvc
        .perform(get("/users").cookie(new Cookie("user-id", "not-uuid")))
        .andExpect(status().isOk())
        .andExpect(view().name("users"))
        .andExpect(model().attribute("isAuthorized", false));
  }

  @Test
  void collectionShouldRenderWhenGatewayReturnsData() throws Exception {
    UUID userId = UUID.randomUUID();
    when(gatewayApi.getUserCollection(userId))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of("img-1")));
    when(gatewayApi.getImage("img-1")).thenReturn(new ImageResponse("img-1", userId, "base64"));

    mockMvc
        .perform(
            get("/users/" + userId + "/collection")
                .cookie(new Cookie("user-id", userId.toString()))
                .cookie(new Cookie("auth-token", "token")))
        .andExpect(status().isOk())
        .andExpect(view().name("collection"))
        .andExpect(model().attribute("ownCollection", true));
  }

  @Test
  void imageShouldRenderImagePage() throws Exception {
    UUID ownerId = UUID.randomUUID();
    when(gatewayApi.getImage("img-2")).thenReturn(new ImageResponse("img-2", ownerId, "base64"));
    when(gatewayApi.getComments("img-2"))
        .thenReturn(
            List.of(
                new CommentResponse(UUID.randomUUID(), "img-2", ownerId, "hello", Instant.now())));

    mockMvc
        .perform(get("/images/img-2"))
        .andExpect(status().isOk())
        .andExpect(view().name("image"))
        .andExpect(model().attributeExists("image"))
        .andExpect(model().attributeExists("comments"));
  }

  @Test
  void loginShouldForwardCookiesAndRedirect() throws Exception {
    UUID userId = UUID.randomUUID();
    HttpHeaders headers = new HttpHeaders();
    headers.add(HttpHeaders.SET_COOKIE, "auth-token=test-token; Path=/; HttpOnly");
    headers.add(HttpHeaders.SET_COOKIE, "user-id=" + userId + "; Path=/; HttpOnly");
    when(gatewayApi.authorize(new AuthorizationRequest("alice", "secret")))
        .thenReturn(
            ResponseEntity.ok().headers(headers).body(new AuthorizationResponse(userId, "t")));

    mockMvc
        .perform(
            post("/auth/login")
                .param("username", "alice")
                .param("password", "secret")
                .param("next", "/users"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/users"))
        .andExpect(
            result -> {
              List<String> cookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
              assertEquals(3, cookies.size());
              assertTrue(cookies.stream().anyMatch(value -> value.contains("auth-token")));
              assertTrue(cookies.stream().anyMatch(value -> value.contains("user-id")));
              assertTrue(cookies.stream().anyMatch(value -> value.contains("username=")));
            });
  }

  @Test
  void loginShouldUseFallbackRedirectForUnsafeNext() throws Exception {
    UUID userId = UUID.randomUUID();
    when(gatewayApi.authorize(new AuthorizationRequest("alice", "secret")))
        .thenReturn(ResponseEntity.ok().body(new AuthorizationResponse(userId, "t")));

    mockMvc
        .perform(
            post("/auth/login")
                .param("username", "alice")
                .param("password", "secret")
                .param("next", "//evil.com"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/"));
  }

  @Test
  void registerShouldRedirectSuccess() throws Exception {
    mockMvc
        .perform(
            post("/auth/register")
                .param("username", "neo")
                .param("password", "pwd")
                .param("next", "/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/?success=registered"));
  }

  @Test
  void registerShouldRedirectErrorWhenGatewayFails() throws Exception {
    when(gatewayApi.register(any())).thenThrow(new RestClientException("down"));

    mockMvc
        .perform(
            post("/auth/register")
                .param("username", "neo")
                .param("password", "pwd")
                .param("next", "/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/?error=registration_failed"));
  }

  @Test
  void registerShouldRedirectWithApiMessageWhenUsernameTaken() throws Exception {
    String responseBody =
        "{\"timestamp\":\"2026-01-01T00:00:00Z\",\"status\":409,\"error\":\"Conflict\","
            + "\"message\":\"Username is already taken\"}";
    when(gatewayApi.register(any()))
        .thenThrow(
            new RestClientResponseException(
                "Conflict", 409, "Conflict", null, responseBody.getBytes(), null));

    mockMvc
        .perform(
            post("/auth/register")
                .param("username", "neo")
                .param("password", "pwd")
                .param("next", "/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/?error=Username%20is%20already%20taken"));
  }

  @Test
  void registerShouldRedirectWithNestedApiMessageWhenMessageContainsJson() throws Exception {
    String responseBody =
        "{\"timestamp\":\"2026-01-01T00:00:00Z\",\"status\":409,\"error\":\"Conflict\","
            + "\"message\":\"{\\\"message\\\":\\\"Username is already taken\\\"}\"}";
    when(gatewayApi.register(any()))
        .thenThrow(
            new RestClientResponseException(
                "Conflict", 409, "Conflict", null, responseBody.getBytes(), null));

    mockMvc
        .perform(
            post("/auth/register")
                .param("username", "neo")
                .param("password", "pwd")
                .param("next", "/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/?error=Username%20is%20already%20taken"));
  }

  @Test
  void logoutShouldExpireCookies() throws Exception {
    mockMvc
        .perform(post("/auth/logout").param("next", "/"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/"))
        .andExpect(
            result ->
                assertTrue(
                    result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                        .anyMatch(value -> value.contains("auth-token=;"))));
  }

  @Test
  void collectionShouldRedirectOnGatewayFailure() throws Exception {
    UUID userId = UUID.randomUUID();
    when(gatewayApi.getUserCollection(userId)).thenThrow(new RestClientException("down"));

    mockMvc
        .perform(get("/users/" + userId + "/collection"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/users?error=collection_unavailable"));
  }

  @Test
  void addImageShouldCallGatewayAndRedirectSuccess() throws Exception {
    UUID userId = UUID.randomUUID();
    mockMvc
        .perform(
            multipart("/me/images")
                .header(HttpHeaders.COOKIE, "auth-token=t; user-id=" + userId)
                .file("imageFile", "abc".getBytes())
                .param("next", "/users"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/users?success=image_added"));

    verify(imageUploadService).uploadToMyCollection(any(MultipartFile.class), any(), any());
  }

  @Test
  void addImageShouldRedirectInvalidWhenFileIsInvalid() throws Exception {
    doThrow(new IllegalArgumentException("bad file"))
        .when(imageUploadService)
        .uploadToMyCollection(any(MultipartFile.class), any(), any());

    mockMvc
        .perform(multipart("/me/images").file("imageFile", new byte[0]).param("next", "/users"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/users?error=image_invalid"));
  }

  @Test
  void addImageShouldRedirectAuthErrorWhenGatewayReturnsUnauthorized() throws Exception {
    doThrow(new HttpClientErrorException(HttpStatus.UNAUTHORIZED))
        .when(imageUploadService)
        .uploadToMyCollection(any(MultipartFile.class), any(), any());

    mockMvc
        .perform(
            multipart("/me/images").file("imageFile", "abc".getBytes()).param("next", "/users"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/users?error=image_auth_failed"));
  }

  @Test
  void addImageShouldRedirectUpstreamErrorWhenGatewayReturns5xx() throws Exception {
    doThrow(new HttpServerErrorException(HttpStatus.BAD_GATEWAY))
        .when(imageUploadService)
        .uploadToMyCollection(any(MultipartFile.class), any(), any());

    mockMvc
        .perform(
            multipart("/me/images").file("imageFile", "abc".getBytes()).param("next", "/users"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/users?error=image_upstream_failed"));
  }

  @Test
  void deleteImageShouldRedirectSuccess() throws Exception {
    UUID userId = UUID.randomUUID();
    when(gatewayApi.removeFromMyCollection(any(), any(), any()))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of()));

    mockMvc
        .perform(
            post("/me/images/delete")
                .header(HttpHeaders.COOKIE, "auth-token=t; user-id=" + userId)
                .param("imageId", "img-1")
                .param("next", "/users"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/users?success=image_deleted"));
  }

  @Test
  void deleteCommentShouldRedirectSuccess() throws Exception {
    UUID commentId = UUID.randomUUID();

    mockMvc
        .perform(
            post("/images/img-1/comments/" + commentId + "/delete").param("next", "/images/img-1"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/images/img-1?success=comment_deleted"));

    verify(gatewayApi).deleteComment(eq("img-1"), eq(commentId), any(), any());
  }

  @Test
  void addCommentShouldRedirectErrorOnGatewayFailure() throws Exception {
    doThrow(new RestClientException("fail"))
        .when(gatewayApi)
        .addComment(eq("img-1"), any(), any(), any(CommentGatewayCreateRequest.class));

    mockMvc
        .perform(
            post("/images/img-1/comments")
                .param("commentText", "hey")
                .param("next", "/images/img-1"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/images/img-1?error=comment_add_failed"));
  }

  private static final class NoOpHtmlViewResolver implements ViewResolver {
    @Override
    public View resolveViewName(String viewName, Locale locale) {
      if (viewName != null && viewName.startsWith("redirect:")) {
        return new RedirectView(viewName.substring("redirect:".length()));
      }
      return new NoOpHtmlView();
    }
  }

  private static final class NoOpHtmlView implements View {
    @Override
    public String getContentType() {
      return "text/html";
    }

    @Override
    public void render(
        Map<String, ?> model,
        HttpServletRequest request,
        jakarta.servlet.http.HttpServletResponse response) {}
  }
}
