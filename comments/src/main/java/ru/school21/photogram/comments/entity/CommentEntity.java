package ru.school21.photogram.comments.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Comment model. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "comments")
public class CommentEntity {
  @Id private UUID id;

  @Column(name = "image_id", nullable = false)
  private String imageId;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "comment_text", nullable = false)
  private String commentText;

  @Column(name = "is_deleted", nullable = false)
  private boolean deleted;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
