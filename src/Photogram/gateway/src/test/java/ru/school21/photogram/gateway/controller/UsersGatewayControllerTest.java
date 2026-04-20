package ru.school21.photogram.gateway.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.school21.photogram.gateway.dto.UserCollectionResponse;
import ru.school21.photogram.gateway.dto.UserSummaryResponse;
import ru.school21.photogram.gateway.error.GlobalExceptionHandler;
import ru.school21.photogram.gateway.service.GatewayService;

@SuppressWarnings("PMD")
class UsersGatewayControllerTest {
  private MockMvc mockMvc;
  private GatewayService gatewayService;

  @BeforeEach
  void setUp() {
    gatewayService = Mockito.mock(GatewayService.class);
    UsersGatewayController controller = new UsersGatewayController(gatewayService);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void addToOwnCollectionShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    when(gatewayService.addImageToMyCollection(Mockito.eq("b64"), Mockito.any()))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of("img-1")));

    mockMvc
        .perform(
            post("/users/me/collections")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"image_base64\":\"b64\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userId").value(userId.toString()));

    verify(gatewayService, times(1)).addImageToMyCollection(Mockito.eq("b64"), Mockito.any());
  }

  @Test
  void removeFromOwnCollectionShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    when(gatewayService.removeImageFromMyCollection(Mockito.eq("img-1"), Mockito.any()))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of()));

    mockMvc
        .perform(
            delete("/users/me/collections")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"image_id\":\"img-1\"}"))
        .andExpect(status().isOk());

    verify(gatewayService, times(1))
        .removeImageFromMyCollection(Mockito.eq("img-1"), Mockito.any());
  }

  @Test
  void getEndpointsShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    when(gatewayService.getUserCollection(userId))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of("img-1")));
    when(gatewayService.getUsers(10, 0))
        .thenReturn(List.of(new UserSummaryResponse(userId, "alice", UUID.randomUUID())));

    mockMvc
        .perform(get("/users/" + userId + "/collections"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userId").value(userId.toString()));

    mockMvc
        .perform(get("/users"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].username").value("alice"));
  }
}
