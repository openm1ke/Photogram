package ru.school21.photogram.users.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.school21.photogram.users.dto.UserCollectionResponse;
import ru.school21.photogram.users.dto.UserSummaryResponse;
import ru.school21.photogram.users.error.GlobalExceptionHandler;
import ru.school21.photogram.users.service.AuthService;
import ru.school21.photogram.users.service.UsersService;
import ru.school21.photogram.users.util.TokenResolver;

class UsersControllerTest {
  private static final String USERS_PATH_PREFIX = "/users/";
  private static final String COLLECTIONS_PATH_SUFFIX = "/collections";
  private static final String IMAGE_ID = "img-1";
  private static final String IMAGE_BODY_PREFIX = "{\"image_id\":\"";
  private static final String IMAGE_BODY_SUFFIX = "\"}";

  private MockMvc mockMvc;
  private UsersService usersService;
  private AuthService authService;
  private TokenResolver tokenResolver;

  @BeforeEach
  void setUp() {
    usersService = Mockito.mock(UsersService.class);
    authService = Mockito.mock(AuthService.class);
    tokenResolver = Mockito.mock(TokenResolver.class);
    UsersController controller = new UsersController(usersService, authService, tokenResolver);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void addImageShouldReturnForbiddenForDifferentUser() throws Exception {
    UUID requestedUserId = UUID.randomUUID();
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.of("t"));
    when(authService.getAuthorizedUserId("t")).thenReturn(UUID.randomUUID());

    mockMvc
        .perform(
            post(USERS_PATH_PREFIX + requestedUserId + COLLECTIONS_PATH_SUFFIX)
                .contentType(MediaType.APPLICATION_JSON)
                .content(IMAGE_BODY_PREFIX + IMAGE_ID + IMAGE_BODY_SUFFIX))
        .andExpect(status().isForbidden());
    verify(authService, times(1)).getAuthorizedUserId("t");
  }

  @Test
  void getCollectionShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    when(usersService.getUserCollection(userId))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of(IMAGE_ID)));

    mockMvc
        .perform(get(USERS_PATH_PREFIX + userId + COLLECTIONS_PATH_SUFFIX))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userId").value(userId.toString()));
    verify(usersService, times(1)).getUserCollection(userId);
  }

  @Test
  void getUsersShouldReturnOk() throws Exception {
    when(usersService.getUsers(10, 0))
        .thenReturn(
            List.of(new UserSummaryResponse(UUID.randomUUID(), "alice", UUID.randomUUID())));

    mockMvc
        .perform(get("/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].username").value("alice"));
    verify(usersService, times(1)).getUsers(10, 0);
  }

  @Test
  void addImageShouldReturnOkForOwner() throws Exception {
    UUID userId = UUID.randomUUID();
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.of("t"));
    when(authService.getAuthorizedUserId("t")).thenReturn(userId);
    when(usersService.addImageToCollection(userId, IMAGE_ID))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of(IMAGE_ID)));

    mockMvc
        .perform(
            post(USERS_PATH_PREFIX + userId + COLLECTIONS_PATH_SUFFIX)
                .contentType(MediaType.APPLICATION_JSON)
                .content(IMAGE_BODY_PREFIX + IMAGE_ID + IMAGE_BODY_SUFFIX))
        .andExpect(status().isOk());

    verify(usersService, times(1)).addImageToCollection(userId, IMAGE_ID);
  }

  @Test
  void removeImageShouldReturnOkForOwner() throws Exception {
    UUID userId = UUID.randomUUID();
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.of("t"));
    when(authService.getAuthorizedUserId("t")).thenReturn(userId);
    when(usersService.removeImageFromCollection(userId, IMAGE_ID))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of()));

    mockMvc
        .perform(
            delete(USERS_PATH_PREFIX + userId + COLLECTIONS_PATH_SUFFIX)
                .contentType(MediaType.APPLICATION_JSON)
                .content(IMAGE_BODY_PREFIX + IMAGE_ID + IMAGE_BODY_SUFFIX))
        .andExpect(status().isOk());

    verify(usersService, times(1)).removeImageFromCollection(userId, IMAGE_ID);
  }

  @Test
  void addImageShouldReturnUnauthorizedWithoutToken() throws Exception {
    UUID requestedUserId = UUID.randomUUID();
    when(tokenResolver.resolve(Mockito.any())).thenReturn(Optional.empty());

    mockMvc
        .perform(
            post(USERS_PATH_PREFIX + requestedUserId + COLLECTIONS_PATH_SUFFIX)
                .contentType(MediaType.APPLICATION_JSON)
                .content(IMAGE_BODY_PREFIX + IMAGE_ID + IMAGE_BODY_SUFFIX))
        .andExpect(status().isUnauthorized());
    verify(tokenResolver, times(1)).resolve(Mockito.any());
  }
}
