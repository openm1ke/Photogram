package ru.school21.photogram.gateway.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ru.school21.photogram.gateway.client.CommentsClient;
import ru.school21.photogram.gateway.client.ImagesClient;
import ru.school21.photogram.gateway.client.UsersClient;
import ru.school21.photogram.gateway.dto.CommentResponse;
import ru.school21.photogram.gateway.dto.ImageCreateRequest;
import ru.school21.photogram.gateway.dto.ImageResponse;
import ru.school21.photogram.gateway.dto.UserCollectionResponse;
import ru.school21.photogram.gateway.dto.UserSummaryResponse;

/** Orchestration layer for cross-service gateway operations. */
@RequiredArgsConstructor
@Service
public class GatewayService {
  private final UsersClient usersClient;
  private final ImagesClient imagesClient;
  private final CommentsClient commentsClient;
  private final AuthContextService authContextService;

  /**
   * Resolves current user, creates image in images service, then adds image id to user collection.
   */
  public UserCollectionResponse addImageToMyCollection(
      String imageBase64, HttpServletRequest request) {
    UUID userId = authContextService.resolveAuthorizedUserId(request);
    ImageResponse image = imagesClient.addImage(new ImageCreateRequest(imageBase64, userId));
    return usersClient.addImageToCollection(userId, image.imageId(), request);
  }

  /**
   * Resolves current user, removes image id from collection, then deletes image in images service.
   */
  public UserCollectionResponse removeImageFromMyCollection(
      String imageId, HttpServletRequest request) {
    UUID userId = authContextService.resolveAuthorizedUserId(request);
    UserCollectionResponse response =
        usersClient.removeImageFromCollection(userId, imageId, request);
    imagesClient.deleteImage(imageId);
    return response;
  }

  /** Returns users page from users service. */
  public List<UserSummaryResponse> getUsers(int limit, int skip) {
    return usersClient.getUsers(limit, skip);
  }

  /** Returns collection of the specified user from users service. */
  public UserCollectionResponse getUserCollection(UUID userId) {
    return usersClient.getUserCollection(userId);
  }

  /** Verifies image exists, resolves current user, then creates comment in comments service. */
  public CommentResponse addComment(
      String imageId, String commentText, HttpServletRequest request) {
    UUID userId = authContextService.resolveAuthorizedUserId(request);
    imagesClient.getImage(imageId);
    return commentsClient.addComment(imageId, commentText, userId);
  }

  /** Deletes comment only when current authorized user is the comment author. */
  public void deleteOwnComment(String imageId, UUID commentId, HttpServletRequest request) {
    UUID userId = authContextService.resolveAuthorizedUserId(request);
    CommentResponse existingComment = commentsClient.getComment(imageId, commentId);
    if (!userId.equals(existingComment.userId())) {
      throw new ResponseStatusException(
          HttpStatus.FORBIDDEN, "Cannot delete another user's comment");
    }
    commentsClient.deleteComment(imageId, commentId);
  }
}
