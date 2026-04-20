package ru.school21.photogram.comments.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.photogram.comments.dto.CommentCreateRequest;
import ru.school21.photogram.comments.dto.CommentResponse;
import ru.school21.photogram.comments.service.CommentsService;

/** Comment endpoints. */
@Validated
@RequiredArgsConstructor
@RestController
public class CommentsController {
  private static final String IMAGE_ID_PATH_VARIABLE = "image_id";

  private final CommentsService commentsService;

  /** Adds comment to image. */
  @PostMapping("/images/{image_id}/comments")
  public CommentResponse addComment(
      @PathVariable(IMAGE_ID_PATH_VARIABLE) String imageId,
      @RequestBody @Valid CommentCreateRequest request) {
    return commentsService.addComment(imageId, request.commentText(), request.userId());
  }

  /** Returns all active comments for image. */
  @GetMapping("/images/{image_id}/comments")
  public List<CommentResponse> getComments(@PathVariable(IMAGE_ID_PATH_VARIABLE) String imageId) {
    return commentsService.getImageComments(imageId);
  }

  /** Returns one active comment for image. */
  @GetMapping("/images/{image_id}/comments/{comment_id}")
  public CommentResponse getComment(
      @PathVariable(IMAGE_ID_PATH_VARIABLE) String imageId,
      @PathVariable("comment_id") UUID commentId) {
    return commentsService.getImageComment(imageId, commentId);
  }

  /** Soft deletes one active comment for image. */
  @DeleteMapping("/images/{image_id}/comments/{comment_id}")
  public void deleteComment(
      @PathVariable(IMAGE_ID_PATH_VARIABLE) String imageId,
      @PathVariable("comment_id") UUID commentId) {
    commentsService.deleteImageComment(imageId, commentId);
  }
}
