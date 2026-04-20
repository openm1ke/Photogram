package ru.school21.photogram.gateway.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import ru.school21.photogram.gateway.dto.ImageCreateRequest;
import ru.school21.photogram.gateway.dto.ImageResponse;

/** Downstream client for images service. */
@Component
public class ImagesClient {
  private final RestClient imagesRestClient;

  /** Creates images service client. */
  public ImagesClient(@Qualifier("imagesRestClient") RestClient imagesRestClient) {
    this.imagesRestClient = imagesRestClient;
  }

  /** Uploads image to images service. */
  public ImageResponse addImage(ImageCreateRequest request) {
    return imagesRestClient
        .post()
        .uri("/images")
        .body(request)
        .retrieve()
        .body(ImageResponse.class);
  }

  /** Returns image by id. */
  public ImageResponse getImage(String imageId) {
    return imagesRestClient
        .get()
        .uri("/images/{imageId}", imageId)
        .retrieve()
        .body(ImageResponse.class);
  }

  /** Deletes image by id. */
  public void deleteImage(String imageId) {
    imagesRestClient
        .method(HttpMethod.DELETE)
        .uri("/images/{imageId}", imageId)
        .retrieve()
        .toBodilessEntity();
  }

  /** Calls images-service {@code GET /healthcheck}. */
  public void healthcheck() {
    imagesRestClient.get().uri("/healthcheck").retrieve().toBodilessEntity();
  }
}
