package ru.school21.photogram.images.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.school21.photogram.images.dto.ImageResponse;
import ru.school21.photogram.images.error.GlobalExceptionHandler;
import ru.school21.photogram.images.service.ImagesService;

class ImagesControllerTest {
  private static final String IMAGE_ID = "img-1";
  private static final String IMAGE_BASE64 = "aGVsbG8=";

  private MockMvc mockMvc;
  private ImagesService imagesService;

  @BeforeEach
  void setUp() {
    imagesService = Mockito.mock(ImagesService.class);
    ImagesController controller = new ImagesController(imagesService);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void addImageShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    when(imagesService.addImage(IMAGE_BASE64, userId))
        .thenReturn(new ImageResponse(IMAGE_ID, userId, IMAGE_BASE64));

    mockMvc
        .perform(
            post("/images")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"image_base64\":\"" + IMAGE_BASE64 + "\",\"user_id\":\"" + userId + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.imageId").value(IMAGE_ID));

    verify(imagesService, times(1)).addImage(IMAGE_BASE64, userId);
  }

  @Test
  void getImageShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    when(imagesService.getImage(IMAGE_ID))
        .thenReturn(new ImageResponse(IMAGE_ID, userId, IMAGE_BASE64));

    mockMvc
        .perform(get("/images/" + IMAGE_ID))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.imageBase64").value(IMAGE_BASE64));

    verify(imagesService, times(1)).getImage(IMAGE_ID);
  }

  @Test
  void deleteImageShouldReturnOk() throws Exception {
    mockMvc.perform(delete("/images/" + IMAGE_ID)).andExpect(status().isOk());

    verify(imagesService, times(1)).deleteImage(IMAGE_ID);
  }
}
