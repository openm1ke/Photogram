package ru.school21.photogram.gateway.controller;

import jakarta.servlet.http.HttpServletRequest;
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
import ru.school21.photogram.gateway.client.CommentsClient;
import ru.school21.photogram.gateway.dto.CommentGatewayCreateRequest;
import ru.school21.photogram.gateway.dto.CommentResponse;
import ru.school21.photogram.gateway.service.GatewayService;

/** Gateway endpoints for image comments. */
@Validated
@RequiredArgsConstructor
@RestController
public class CommentsGatewayController {
  private final GatewayService gatewayService;
  private final CommentsClient commentsClient;

  /** Adds comment for currently authorized user (user id resolved from cookie/token context). */
  @PostMapping("/images/{image_id}/comments")
  public CommentResponse addComment(
      @PathVariable("image_id") String imageId,
      @RequestBody @Valid CommentGatewayCreateRequest request,
      HttpServletRequest httpServletRequest) {
    return gatewayService.addComment(imageId, request.commentText(), httpServletRequest);
  }

  /** Returns all comments by image id. */
  @GetMapping("/images/{image_id}/comments")
  public List<CommentResponse> getComments(@PathVariable("image_id") String imageId) {
    return commentsClient.getComments(imageId);
  }

  /** Deletes own comment by image/comment ids. */
  @DeleteMapping("/images/{image_id}/comments/{comment_id}")
  public void deleteComment(
      @PathVariable("image_id") String imageId,
      @PathVariable("comment_id") UUID commentId,
      HttpServletRequest httpServletRequest) {
    gatewayService.deleteOwnComment(imageId, commentId, httpServletRequest);
  }
}
