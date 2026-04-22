package ru.school21.photogram.comments;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.school21.photogram.comments.entity.CommentEntity;
import ru.school21.photogram.comments.repository.CommentRepository;

@SpringBootTest
@ActiveProfiles("local")
class CommentsPersistenceIntegrationTest {
  @Autowired private CommentRepository commentRepository;

  @Test
  void shouldPersistAndFilterSoftDeletedComments() {
    String imageId = "img-integration";
    UUID userId = UUID.randomUUID();

    CommentEntity active = new CommentEntity();
    active.setId(UUID.randomUUID());
    active.setImageId(imageId);
    active.setUserId(userId);
    active.setCommentText("visible");
    active.setDeleted(false);
    active.setCreatedAt(Instant.now());
    commentRepository.save(active);

    CommentEntity deleted = new CommentEntity();
    deleted.setId(UUID.randomUUID());
    deleted.setImageId(imageId);
    deleted.setUserId(userId);
    deleted.setCommentText("hidden");
    deleted.setDeleted(true);
    deleted.setCreatedAt(Instant.now().plusSeconds(1));
    commentRepository.save(deleted);

    assertEquals(
        1,
        commentRepository.findByImageIdAndDeletedFalseOrderByCreatedAtAsc(imageId).size(),
        "Only non-deleted comments should be returned");
  }
}
