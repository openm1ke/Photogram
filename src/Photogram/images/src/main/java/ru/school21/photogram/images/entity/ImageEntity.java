package ru.school21.photogram.images.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Image model. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "images")
public class ImageEntity {
  @Id private String id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Lob
  @Column(name = "image_base64", nullable = false, columnDefinition = "TEXT")
  private String imageBase64;

  @Column(name = "is_deleted", nullable = false)
  private boolean deleted;
}
