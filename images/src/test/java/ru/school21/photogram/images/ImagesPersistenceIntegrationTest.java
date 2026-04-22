package ru.school21.photogram.images;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.school21.photogram.images.entity.ImageEntity;
import ru.school21.photogram.images.repository.ImageRepository;

@SpringBootTest
@ActiveProfiles("local")
class ImagesPersistenceIntegrationTest {
  @Autowired private ImageRepository imageRepository;

  @Test
  void shouldPersistAndFilterSoftDeletedImage() {
    String imageId = "img-integration";
    UUID userId = UUID.randomUUID();

    ImageEntity active = new ImageEntity();
    active.setId(imageId);
    active.setUserId(userId);
    active.setImageBase64("base64-active");
    active.setDeleted(false);
    imageRepository.save(active);

    ImageEntity deleted = new ImageEntity();
    deleted.setId("img-deleted");
    deleted.setUserId(userId);
    deleted.setImageBase64("base64-deleted");
    deleted.setDeleted(true);
    imageRepository.save(deleted);

    assertEquals(
        imageId,
        imageRepository.findByIdAndDeletedFalse(imageId).orElseThrow().getId(),
        "Active image should be returned by filtered query");
  }
}
