package ru.school21.photogram.images.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.school21.photogram.images.entity.ImageEntity;

/** Repository for images. */
public interface ImageRepository extends JpaRepository<ImageEntity, String> {
  /** Returns active image by id. */
  Optional<ImageEntity> findByIdAndDeletedFalse(String id);
}
