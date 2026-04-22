package ru.school21.photogram.images.service;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.school21.photogram.images.dto.ImageResponse;
import ru.school21.photogram.images.entity.ImageEntity;
import ru.school21.photogram.images.error.BadRequestException;
import ru.school21.photogram.images.error.NotFoundException;
import ru.school21.photogram.images.repository.ImageRepository;

/** Business logic for images. */
@RequiredArgsConstructor
@Service
public class ImagesService {
  private final ImageRepository imageRepository;

  /** Adds new image and returns created payload. */
  @Transactional
  public ImageResponse addImage(String imageBase64, UUID userId) {
    if (imageBase64 == null || imageBase64.isBlank()) {
      throw new BadRequestException("image_base64 is required");
    }

    ImageEntity image = new ImageEntity();
    image.setId(UUID.randomUUID().toString());
    image.setUserId(userId);
    image.setImageBase64(imageBase64);
    image.setDeleted(false);
    ImageEntity saved = imageRepository.save(image);
    return toImageResponse(saved);
  }

  /** Returns active image by id. */
  public ImageResponse getImage(String imageId) {
    return toImageResponse(getExistingActiveImage(imageId));
  }

  /** Soft deletes existing active image by id. */
  @Transactional
  public void deleteImage(String imageId) {
    ImageEntity image = getExistingActiveImage(imageId);
    image.setDeleted(true);
    imageRepository.save(image);
  }

  private ImageEntity getExistingActiveImage(String imageId) {
    if (imageId == null || imageId.isBlank()) {
      throw new BadRequestException("image_id is required");
    }
    return imageRepository
        .findByIdAndDeletedFalse(imageId)
        .orElseThrow(() -> new NotFoundException("Image not found: " + imageId));
  }

  private ImageResponse toImageResponse(ImageEntity imageEntity) {
    return new ImageResponse(
        imageEntity.getId(), imageEntity.getUserId(), imageEntity.getImageBase64());
  }
}
