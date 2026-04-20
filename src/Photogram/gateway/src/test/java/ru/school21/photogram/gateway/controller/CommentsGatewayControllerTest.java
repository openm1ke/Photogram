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
import ru.school21.photogram.gateway.client.CommentsClient;
import ru.school21.photogram.gateway.dto.CommentResponse;
import ru.school21.photogram.gateway.error.GlobalExceptionHandler;
import ru.school21.photogram.gateway.service.GatewayService;

@SuppressWarnings("PMD")
class CommentsGatewayControllerTest {
  private MockMvc mockMvc;
  private GatewayService gatewayService;
  private CommentsClient commentsClient;

  @BeforeEach
  void setUp() {
    gatewayService = Mockito.mock(GatewayService.class);
    commentsClient = Mockito.mock(CommentsClient.class);
    CommentsGatewayController controller =
        new CommentsGatewayController(gatewayService, commentsClient);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void addCommentShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    UUID commentId = UUID.randomUUID();
    when(gatewayService.addComment(Mockito.eq("img-1"), Mockito.eq("hello"), Mockito.any()))
        .thenReturn(new CommentResponse(commentId, "img-1", userId, "hello"));

    mockMvc
        .perform(
            post("/images/img-1/comments")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"comment_text\":\"hello\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.commentId").value(commentId.toString()));
  }

  @Test
  void getAndDeleteShouldDelegate() throws Exception {
    UUID userId = UUID.randomUUID();
    UUID commentId = UUID.randomUUID();
    when(commentsClient.getComments("img-1"))
        .thenReturn(List.of(new CommentResponse(commentId, "img-1", userId, "hello")));

    mockMvc
        .perform(get("/images/img-1/comments"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].commentText").value("hello"));

    mockMvc.perform(delete("/images/img-1/comments/" + commentId)).andExpect(status().isOk());
    verify(gatewayService, times(1))
        .deleteOwnComment(Mockito.eq("img-1"), Mockito.eq(commentId), Mockito.any());
  }
}
