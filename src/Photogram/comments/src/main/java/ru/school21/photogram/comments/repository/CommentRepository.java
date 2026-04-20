package ru.school21.photogram.comments.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.school21.photogram.comments.entity.CommentEntity;

/** Repository for image comments. */
public interface CommentRepository extends JpaRepository<CommentEntity, UUID> {
  /** Returns all active comments for image in creation order. */
  List<CommentEntity> findByImageIdAndDeletedFalseOrderByCreatedAtAsc(String imageId);

  /** Returns active comment by id and image id. */
  Optional<CommentEntity> findByIdAndImageIdAndDeletedFalse(UUID id, String imageId);
}
