package ru.school21.photogram.gateway.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.photogram.gateway.client.ImagesClient;
import ru.school21.photogram.gateway.dto.ImageResponse;

/** Images endpoints in gateway. */
@RequiredArgsConstructor
@RestController
public class ImagesGatewayController {
  private final ImagesClient imagesClient;

  /** Returns image by id. */
  @GetMapping("/images/{image_id}")
  public ImageResponse getImage(@PathVariable("image_id") String imageId) {
    return imagesClient.getImage(imageId);
  }
}
