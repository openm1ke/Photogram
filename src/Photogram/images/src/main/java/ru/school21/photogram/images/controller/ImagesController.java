package ru.school21.photogram.images.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.photogram.images.dto.ImageCreateRequest;
import ru.school21.photogram.images.dto.ImageResponse;
import ru.school21.photogram.images.service.ImagesService;

/** Image endpoints. */
@Validated
@RequiredArgsConstructor
@RestController
public class ImagesController {
  private static final String IMAGE_ID_PATH_VARIABLE = "image_id";

  private final ImagesService imagesService;

  /** Uploads new image. */
  @PostMapping("/images")
  public ImageResponse addImage(@RequestBody @Valid ImageCreateRequest request) {
    return imagesService.addImage(request.imageBase64(), request.userId());
  }

  /** Returns active image by id. */
  @GetMapping("/images/{image_id}")
  public ImageResponse getImage(@PathVariable(IMAGE_ID_PATH_VARIABLE) String imageId) {
    return imagesService.getImage(imageId);
  }

  /** Soft deletes active image by id. */
  @DeleteMapping("/images/{image_id}")
  public void deleteImage(@PathVariable(IMAGE_ID_PATH_VARIABLE) String imageId) {
    imagesService.deleteImage(imageId);
  }
}
