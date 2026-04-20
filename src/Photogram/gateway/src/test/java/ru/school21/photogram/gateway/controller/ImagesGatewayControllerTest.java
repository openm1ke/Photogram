package ru.school21.photogram.gateway.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.school21.photogram.gateway.dto.ImageResponse;
import ru.school21.photogram.gateway.error.GlobalExceptionHandler;
import ru.school21.photogram.gateway.service.GatewayService;

@SuppressWarnings("PMD")
class ImagesGatewayControllerTest {
  private MockMvc mockMvc;
  private GatewayService gatewayService;

  @BeforeEach
  void setUp() {
    gatewayService = Mockito.mock(GatewayService.class);
    ImagesGatewayController controller = new ImagesGatewayController(gatewayService);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void getImageShouldReturnOk() throws Exception {
    when(gatewayService.getImage("img-1"))
        .thenReturn(new ImageResponse("img-1", UUID.randomUUID(), "b64"));

    mockMvc
        .perform(get("/images/img-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.imageId").value("img-1"));
  }
}
