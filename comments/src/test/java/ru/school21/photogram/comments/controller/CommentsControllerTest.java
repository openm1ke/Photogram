package ru.school21.photogram.comments.controller;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.school21.photogram.comments.dto.CommentResponse;
import ru.school21.photogram.comments.error.GlobalExceptionHandler;
import ru.school21.photogram.comments.service.CommentsService;

class CommentsControllerTest {
  private static final String IMAGE_ID = "img-1";
  private static final String COMMENT_TEXT = "hello";

  private MockMvc mockMvc;
  private CommentsService commentsService;

  @BeforeEach
  void setUp() {
    commentsService = Mockito.mock(CommentsService.class);
    CommentsController controller = new CommentsController(commentsService);
    mockMvc =
        MockMvcBuilders.standaloneSetup(controller)
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void addCommentShouldReturnOk() throws Exception {
    UUID userId = UUID.randomUUID();
    UUID commentId = UUID.randomUUID();
    when(commentsService.addComment(IMAGE_ID, COMMENT_TEXT, userId))
        .thenReturn(new CommentResponse(commentId, IMAGE_ID, userId, COMMENT_TEXT, Instant.now()));

    mockMvc
        .perform(
            post("/images/img-1/comments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"comment_text\":\"" + COMMENT_TEXT + "\",\"user_id\":\"" + userId + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.commentId").value(commentId.toString()));

    verify(commentsService, times(1)).addComment(IMAGE_ID, COMMENT_TEXT, userId);
  }

  @Test
  void getCommentsShouldReturnOk() throws Exception {
    when(commentsService.getImageComments(IMAGE_ID))
        .thenReturn(
            List.of(
                new CommentResponse(
                    UUID.randomUUID(), IMAGE_ID, UUID.randomUUID(), "first", Instant.now())));

    mockMvc
        .perform(get("/images/img-1/comments"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].imageId").value("img-1"));

    verify(commentsService, times(1)).getImageComments(IMAGE_ID);
  }

  @Test
  void getCommentShouldReturnOk() throws Exception {
    UUID commentId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    when(commentsService.getImageComment(IMAGE_ID, commentId))
        .thenReturn(new CommentResponse(commentId, IMAGE_ID, userId, "first", Instant.now()));

    mockMvc
        .perform(get("/images/img-1/comments/" + commentId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.userId").value(userId.toString()));

    verify(commentsService, times(1)).getImageComment(IMAGE_ID, commentId);
  }

  @Test
  void deleteCommentShouldReturnOk() throws Exception {
    UUID commentId = UUID.randomUUID();

    mockMvc
        .perform(delete("/images/" + IMAGE_ID + "/comments/" + commentId))
        .andExpect(status().isOk());

    verify(commentsService, times(1)).deleteImageComment(IMAGE_ID, commentId);
  }
}
