package ru.school21.photogram.gateway.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.school21.photogram.gateway.client.UsersClient;
import ru.school21.photogram.gateway.dto.AuthorizationResponse;
import ru.school21.photogram.gateway.dto.UserRegistrationResponse;
import ru.school21.photogram.gateway.error.GlobalExceptionHandler;
import ru.school21.photogram.gateway.service.AuthContextService;

class AuthGatewayControllerTest {
  private MockMvc mockMvc;
  private UsersClient usersClient;
  private AuthContextService authContextService;

  @BeforeEach
  void setUp() {
    usersClient = Mockito.mock(UsersClient.class);
    authContextService = Mockito.mock(AuthContextService.class);
    AuthGatewayController controller = new AuthGatewayController(usersClient, authContextService);
    ReflectionTestUtils.setField(controller, "userIdCookieName", "user-id");
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void registrationShouldReturnCreated() throws Exception {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();
    when(usersClient.register(Mockito.any()))
        .thenReturn(new UserRegistrationResponse(userId, "alice", collectionId));

    mockMvc
        .perform(
            post("/registration")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"secret\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.userId").value(userId.toString()));

    verify(usersClient, times(1)).register(Mockito.any());
  }

  @Test
  @SuppressWarnings("PMD.UnitTestContainsTooManyAsserts")
  void authorizationShouldForwardCookieHeader() throws Exception {
    HttpHeaders headers = new HttpHeaders();
    headers.add(HttpHeaders.SET_COOKIE, "auth-token=token-value; Path=/; HttpOnly");
    ResponseEntity<AuthorizationResponse> downstream =
        ResponseEntity.ok()
            .headers(headers)
            .body(new AuthorizationResponse(UUID.randomUUID(), "token-value"));
    when(usersClient.authorize(Mockito.any())).thenReturn(downstream);

    mockMvc
        .perform(
            post("/authorization")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"alice\",\"password\":\"secret\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.token").value("token-value"))
        .andExpect(
            header()
                .string(
                    HttpHeaders.SET_COOKIE,
                    org.hamcrest.Matchers.containsString("auth-token=token-value")));

    verify(usersClient, times(1)).authorize(Mockito.any());
    verify(authContextService, times(1)).registerAuthorizedToken(Mockito.any());
  }
}
