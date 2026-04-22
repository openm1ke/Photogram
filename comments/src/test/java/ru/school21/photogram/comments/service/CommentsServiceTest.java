package ru.school21.photogram.comments.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.school21.photogram.comments.entity.CommentEntity;
import ru.school21.photogram.comments.error.BadRequestException;
import ru.school21.photogram.comments.error.NotFoundException;
import ru.school21.photogram.comments.repository.CommentRepository;

@ExtendWith(MockitoExtension.class)
class CommentsServiceTest {
  private static final String IMAGE_ID = "img-1";
  private static final String HELLO_TEXT = "hello";

  @Mock private CommentRepository commentRepository;

  @InjectMocks private CommentsService commentsService;

  @Test
  void addCommentShouldPersistComment() {
    UUID userId = UUID.randomUUID();
    CommentEntity saved = new CommentEntity();
    saved.setId(UUID.randomUUID());
    saved.setImageId(IMAGE_ID);
    saved.setUserId(userId);
    saved.setCommentText(HELLO_TEXT);
    saved.setCreatedAt(Instant.now());

    when(commentRepository.save(any(CommentEntity.class))).thenReturn(saved);

    assertEquals(
        HELLO_TEXT,
        commentsService.addComment(IMAGE_ID, HELLO_TEXT, userId).commentText(),
        "Returned comment text should match saved entity");
  }

  @Test
  void addCommentShouldFailWhenImageIdIsBlank() {
    assertThrows(
        BadRequestException.class,
        () -> commentsService.addComment(" ", HELLO_TEXT, UUID.randomUUID()),
        "Blank image id should be rejected");
  }

  @Test
  void addCommentShouldFailWhenCommentTextIsBlank() {
    assertThrows(
        BadRequestException.class,
        () -> commentsService.addComment(IMAGE_ID, " ", UUID.randomUUID()),
        "Blank comment text should be rejected");
  }

  @Test
  void getImageCommentsShouldReturnMappedList() {
    UUID userId = UUID.randomUUID();
    CommentEntity first = new CommentEntity();
    first.setId(UUID.randomUUID());
    first.setImageId(IMAGE_ID);
    first.setUserId(userId);
    first.setCommentText("first");
    first.setCreatedAt(Instant.now());
    when(commentRepository.findByImageIdAndDeletedFalseOrderByCreatedAtAsc(IMAGE_ID))
        .thenReturn(List.of(first));

    assertEquals(
        1,
        commentsService.getImageComments(IMAGE_ID).size(),
        "Comment list size should match repository result");
  }

  @Test
  void getImageCommentShouldFailForMissingComment() {
    UUID commentId = UUID.randomUUID();
    when(commentRepository.findByIdAndImageIdAndDeletedFalse(commentId, IMAGE_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        NotFoundException.class,
        () -> commentsService.getImageComment(IMAGE_ID, commentId),
        "Missing comment should return not found");
  }

  @Test
  void getImageCommentShouldReturnCommentWhenExists() {
    UUID commentId = UUID.randomUUID();
    UUID userId = UUID.randomUUID();
    CommentEntity existing = new CommentEntity();
    existing.setId(commentId);
    existing.setImageId(IMAGE_ID);
    existing.setUserId(userId);
    existing.setCommentText(HELLO_TEXT);
    when(commentRepository.findByIdAndImageIdAndDeletedFalse(commentId, IMAGE_ID))
        .thenReturn(Optional.of(existing));

    assertEquals(
        commentId,
        commentsService.getImageComment(IMAGE_ID, commentId).commentId(),
        "Existing comment should be returned");
  }

  @Test
  void getImageCommentsShouldFailWhenImageIdIsBlank() {
    assertThrows(
        BadRequestException.class,
        () -> commentsService.getImageComments(" "),
        "Blank image id should be rejected for listing comments");
  }

  @Test
  void deleteImageCommentShouldFailForMissingComment() {
    UUID commentId = UUID.randomUUID();
    when(commentRepository.findByIdAndImageIdAndDeletedFalse(commentId, IMAGE_ID))
        .thenReturn(Optional.empty());

    assertThrows(
        NotFoundException.class,
        () -> commentsService.deleteImageComment(IMAGE_ID, commentId),
        "Delete should fail for missing comment");
  }

  @Test
  void deleteImageCommentShouldMarkCommentAsDeleted() {
    UUID commentId = UUID.randomUUID();
    CommentEntity comment = new CommentEntity();
    comment.setId(commentId);
    comment.setImageId(IMAGE_ID);
    comment.setDeleted(false);
    when(commentRepository.findByIdAndImageIdAndDeletedFalse(commentId, IMAGE_ID))
        .thenReturn(Optional.of(comment));

    commentsService.deleteImageComment(IMAGE_ID, commentId);

    assertTrue(comment.isDeleted(), "Deleted flag should be set");
  }
}
