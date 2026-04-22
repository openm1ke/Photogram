package ru.school21.photogram.gateway.client;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.school21.photogram.gateway.dto.CommentCreateRequest;
import ru.school21.photogram.gateway.dto.CommentResponse;

/** Downstream client for comments service. */
@Component
public class CommentsClient {
  private final RestClient commentsRestClient;

  /** Creates comments service client. */
  public CommentsClient(@Qualifier("commentsRestClient") RestClient commentsRestClient) {
    this.commentsRestClient = commentsRestClient;
  }

  /** Adds comment to image. */
  public CommentResponse addComment(String imageId, String commentText, UUID userId) {
    return commentsRestClient
        .post()
        .uri("/images/{imageId}/comments", imageId)
        .body(new CommentCreateRequest(commentText, userId))
        .retrieve()
        .body(CommentResponse.class);
  }

  /** Returns comments for image. */
  public List<CommentResponse> getComments(String imageId) {
    return commentsRestClient
        .get()
        .uri("/images/{imageId}/comments", imageId)
        .retrieve()
        .body(new ParameterizedTypeReference<>() {});
  }

  /** Returns concrete comment. */
  public CommentResponse getComment(String imageId, UUID commentId) {
    return commentsRestClient
        .get()
        .uri("/images/{imageId}/comments/{commentId}", imageId, commentId)
        .retrieve()
        .body(CommentResponse.class);
  }

  /** Deletes comment. */
  public void deleteComment(String imageId, UUID commentId) {
    commentsRestClient
        .method(HttpMethod.DELETE)
        .uri("/images/{imageId}/comments/{commentId}", imageId, commentId)
        .retrieve()
        .toBodilessEntity();
  }

  /** Calls comments-service {@code GET /healthcheck}. */
  public void healthcheck() {
    commentsRestClient.get().uri("/healthcheck").retrieve().toBodilessEntity();
  }
}
