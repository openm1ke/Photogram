package ru.school21.photogram.gateway.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.photogram.gateway.dto.ImageResponse;
import ru.school21.photogram.gateway.service.GatewayService;

/** Images endpoints in gateway. */
@RequiredArgsConstructor
@RestController
public class ImagesGatewayController {
  private final GatewayService gatewayService;

  /** Returns image by id. */
  @GetMapping("/images/{image_id}")
  public ImageResponse getImage(@PathVariable("image_id") String imageId) {
    return gatewayService.getImage(imageId);
  }
}
