package ru.school21.photogram.images.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.school21.photogram.images.entity.ImageEntity;
import ru.school21.photogram.images.error.BadRequestException;
import ru.school21.photogram.images.error.NotFoundException;
import ru.school21.photogram.images.repository.ImageRepository;

@ExtendWith(MockitoExtension.class)
class ImagesServiceTest {
  private static final String IMAGE_BASE64 = "aGVsbG8=";
  private static final String IMAGE_ID = "img-1";

  @Mock private ImageRepository imageRepository;

  @InjectMocks private ImagesService imagesService;

  @Test
  void addImageShouldPersistImage() {
    UUID userId = UUID.randomUUID();
    ImageEntity saved = new ImageEntity();
    saved.setId(IMAGE_ID);
    saved.setUserId(userId);
    saved.setImageBase64(IMAGE_BASE64);
    saved.setDeleted(false);
    when(imageRepository.save(any(ImageEntity.class))).thenReturn(saved);

    assertEquals(
        IMAGE_ID,
        imagesService.addImage(IMAGE_BASE64, userId).imageId(),
        "Service should return persisted image id");
  }

  @Test
  void addImageShouldFailForBlankImage() {
    assertThrows(
        BadRequestException.class,
        () -> imagesService.addImage(" ", UUID.randomUUID()),
        "Blank image payload should be rejected");
  }

  @Test
  void getImageShouldFailWhenMissing() {
    when(imageRepository.findByIdAndDeletedFalse(IMAGE_ID)).thenReturn(Optional.empty());

    assertThrows(
        NotFoundException.class,
        () -> imagesService.getImage(IMAGE_ID),
        "Missing image should return not found");
  }

  @Test
  void getImageShouldReturnImageWhenExists() {
    UUID userId = UUID.randomUUID();
    ImageEntity image = new ImageEntity();
    image.setId(IMAGE_ID);
    image.setUserId(userId);
    image.setImageBase64(IMAGE_BASE64);
    image.setDeleted(false);
    when(imageRepository.findByIdAndDeletedFalse(IMAGE_ID)).thenReturn(Optional.of(image));

    assertEquals(
        IMAGE_BASE64,
        imagesService.getImage(IMAGE_ID).imageBase64(),
        "Existing image should be returned");
  }

  @Test
  void deleteImageShouldFailForMissingImage() {
    when(imageRepository.findByIdAndDeletedFalse(IMAGE_ID)).thenReturn(Optional.empty());

    assertThrows(
        NotFoundException.class,
        () -> imagesService.deleteImage(IMAGE_ID),
        "Delete should fail for missing image");
  }

  @Test
  void deleteImageShouldMarkImageAsDeleted() {
    ImageEntity image = new ImageEntity();
    image.setId(IMAGE_ID);
    image.setDeleted(false);
    when(imageRepository.findByIdAndDeletedFalse(IMAGE_ID)).thenReturn(Optional.of(image));

    imagesService.deleteImage(IMAGE_ID);

    assertTrue(image.isDeleted(), "Deleted flag should be set");
  }
}
