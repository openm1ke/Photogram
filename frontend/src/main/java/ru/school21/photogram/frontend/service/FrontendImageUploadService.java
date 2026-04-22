package ru.school21.photogram.frontend.service;

import java.io.IOException;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import ru.school21.photogram.frontend.gateway.GatewayApi;
import ru.school21.photogram.frontend.gateway.dto.ImageBase64Request;

/** Handles frontend image upload pipeline: multipart file -> base64 -> gateway call. */
@Service
public class FrontendImageUploadService {
  private final GatewayApi gatewayApi;
  private final long maxFileSizeBytes;

  /** Creates image upload service. */
  public FrontendImageUploadService(
      GatewayApi gatewayApi,
      @Value("${frontend.upload.max-file-size-bytes:5242880}") long maxFileSizeBytes) {
    this.gatewayApi = gatewayApi;
    this.maxFileSizeBytes = maxFileSizeBytes;
  }

  /** Converts file to base64 and sends it to gateway as image upload request. */
  public void uploadToMyCollection(
      MultipartFile imageFile, String cookieHeader, String authorizationHeader) {
    validateImageFile(imageFile);
    String imageBase64 = encodeFileToBase64(imageFile);
    gatewayApi.addToMyCollection(
        cookieHeader, authorizationHeader, new ImageBase64Request(imageBase64));
  }

  private void validateImageFile(MultipartFile imageFile) {
    if (imageFile == null || imageFile.isEmpty()) {
      throw new IllegalArgumentException("Image file is required");
    }
    String contentType = imageFile.getContentType();
    if (contentType == null || !contentType.startsWith("image/")) {
      throw new IllegalArgumentException("Only image files are allowed");
    }
    if (imageFile.getSize() > maxFileSizeBytes) {
      throw new IllegalArgumentException("Image file is too large");
    }
  }

  private String encodeFileToBase64(MultipartFile imageFile) {
    try {
      return Base64.getEncoder().encodeToString(imageFile.getBytes());
    } catch (IOException exception) {
      throw new RestClientException("Failed to read uploaded image", exception);
    }
  }
}
