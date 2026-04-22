package ru.school21.photogram.comments.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.school21.photogram.comments.dto.CommentResponse;
import ru.school21.photogram.comments.entity.CommentEntity;
import ru.school21.photogram.comments.error.BadRequestException;
import ru.school21.photogram.comments.error.NotFoundException;
import ru.school21.photogram.comments.repository.CommentRepository;

/** Business logic for comments. */
@RequiredArgsConstructor
@Service
public class CommentsService {
  private final CommentRepository commentRepository;

  /** Adds comment to image. */
  @Transactional
  public CommentResponse addComment(String imageId, String commentText, UUID userId) {
    if (imageId == null || imageId.isBlank()) {
      throw new BadRequestException("image_id is required");
    }
    if (commentText == null || commentText.isBlank()) {
      throw new BadRequestException("comment_text is required");
    }

    CommentEntity comment = new CommentEntity();
    comment.setId(UUID.randomUUID());
    comment.setImageId(imageId);
    comment.setUserId(userId);
    comment.setCommentText(commentText);
    comment.setDeleted(false);
    comment.setCreatedAt(Instant.now());
    CommentEntity saved = commentRepository.save(comment);
    return toCommentResponse(saved);
  }

  /** Returns all active comments for image. */
  public List<CommentResponse> getImageComments(String imageId) {
    if (imageId == null || imageId.isBlank()) {
      throw new BadRequestException("image_id is required");
    }
    return commentRepository.findByImageIdAndDeletedFalseOrderByCreatedAtAsc(imageId).stream()
        .map(this::toCommentResponse)
        .toList();
  }

  /** Returns active comment by image and comment id. */
  public CommentResponse getImageComment(String imageId, UUID commentId) {
    return toCommentResponse(getExistingActiveComment(imageId, commentId));
  }

  /** Soft deletes active comment by image and comment id. */
  @Transactional
  public void deleteImageComment(String imageId, UUID commentId) {
    CommentEntity comment = getExistingActiveComment(imageId, commentId);
    comment.setDeleted(true);
    commentRepository.save(comment);
  }

  private CommentEntity getExistingActiveComment(String imageId, UUID commentId) {
    if (imageId == null || imageId.isBlank()) {
      throw new BadRequestException("image_id is required");
    }
    return commentRepository
        .findByIdAndImageIdAndDeletedFalse(commentId, imageId)
        .orElseThrow(
            () ->
                new NotFoundException(
                    "Comment not found for image: " + imageId + ", comment: " + commentId));
  }

  private CommentResponse toCommentResponse(CommentEntity commentEntity) {
    return new CommentResponse(
        commentEntity.getId(),
        commentEntity.getImageId(),
        commentEntity.getUserId(),
        commentEntity.getCommentText(),
        commentEntity.getCreatedAt());
  }
}
