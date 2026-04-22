package ru.school21.photogram.users.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.school21.photogram.users.dto.UserRegistrationResponse;
import ru.school21.photogram.users.error.GlobalExceptionHandler;
import ru.school21.photogram.users.service.AuthResult;
import ru.school21.photogram.users.service.AuthService;
import ru.school21.photogram.users.util.TokenResolver;

class AuthControllerTest {
  private static final String COOKIE_NAME = "auth-token";
  private static final String AUTHORIZATION_PATH = "/authorization";
  private static final String TOKEN = "token";

  private MockMvc mockMvc;
  private AuthService authService;
  private TokenResolver tokenResolver;

  @BeforeEach
  void setUp() {
    authService = Mockito.mock(AuthService.class);
    tokenResolver = Mockito.mock(TokenResolver.class);
    AuthController controller = new AuthController(authService, tokenResolver);
    ReflectionTestUtils.setField(controller, "cookieName", COOKIE_NAME);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void registrationShouldReturnCreated() throws Exception {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();
    when(authService.register(Mockito.any()))
        .thenReturn(new UserRegistrationResponse(userId, "alice", collectionId));

    mockMvc
        .perform(
            post("/registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"secret\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value(userId.toString()));
    verify(authService, times(1)).register(Mockito.any());
  }

  @Test
  void authorizationShouldSetCookie() throws Exception {
    when(authService.authorize("alice", "secret"))
        .thenReturn(new AuthResult(UUID.randomUUID(), "token-value"));

    mockMvc
        .perform(
            post(AUTHORIZATION_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"secret\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").value("token-value"))
        .andExpect(
            header().string("Set-Cookie", org.hamcrest.Matchers.containsString(COOKIE_NAME)));
    verify(authService, times(1)).authorize("alice", "secret");
  }

  @Test
  void checkAuthorizationShouldReturnUnauthorizedWithoutToken() throws Exception {
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.empty());

    mockMvc.perform(get(AUTHORIZATION_PATH)).andExpect(status().isUnauthorized());
    verify(tokenResolver, times(1)).resolve(Mockito.any());
  }

  @Test
  void checkAuthorizationShouldReturnOkForValidToken() throws Exception {
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.of(TOKEN));
    when(authService.isAuthorized(TOKEN)).thenReturn(true);

    mockMvc.perform(get(AUTHORIZATION_PATH)).andExpect(status().isOk());
    verify(authService, times(1)).isAuthorized(TOKEN);
  }

  @Test
  void checkAuthorizationShouldReturnUnauthorizedForInactiveToken() throws Exception {
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.of(TOKEN));
    when(authService.isAuthorized(TOKEN)).thenReturn(false);

    mockMvc.perform(get(AUTHORIZATION_PATH)).andExpect(status().isUnauthorized());
    verify(authService, times(1)).isAuthorized(TOKEN);
  }

  @Test
  void getAuthorizedUserShouldReturnUserIdForValidToken() throws Exception {
    UUID userId = UUID.randomUUID();
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.of(TOKEN));
    when(authService.getAuthorizedUserId(TOKEN)).thenReturn(userId);

    mockMvc
        .perform(get(AUTHORIZATION_PATH + "/me"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userId").value(userId.toString()))
        .andExpect(jsonPath("$.token").value(TOKEN));
    verify(authService, times(1)).getAuthorizedUserId(TOKEN);
  }

  @Test
  void getAuthorizedUserShouldReturnUnauthorizedWithoutToken() throws Exception {
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.empty());

    mockMvc.perform(get(AUTHORIZATION_PATH + "/me")).andExpect(status().isUnauthorized());
    verify(tokenResolver, times(1)).resolve(Mockito.any());
  }
}
