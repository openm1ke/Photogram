package ru.school21.photogram.frontend.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockMultipartFile;
import ru.school21.photogram.frontend.gateway.GatewayApi;

class FrontendImageUploadServiceTest {
  private static final String FILE_PARAM_NAME = "imageFile";
  private static final String COOKIE_HEADER = "auth-token=t";
  private static final String AUTHORIZATION_HEADER = "Bearer token";

  @Test
  void uploadShouldConvertImageToBase64AndCallGateway() {
    GatewayApi gatewayApi = Mockito.mock(GatewayApi.class);
    FrontendImageUploadService service = new FrontendImageUploadService(gatewayApi, 1024 * 1024);
    byte[] bytes = "image-content".getBytes(StandardCharsets.UTF_8);
    MockMultipartFile file = new MockMultipartFile(FILE_PARAM_NAME, "a.png", "image/png", bytes);
    String expectedBase64 = Base64.getEncoder().encodeToString(bytes);

    service.uploadToMyCollection(file, COOKIE_HEADER, AUTHORIZATION_HEADER);

    verify(gatewayApi)
        .addToMyCollection(
            any(), any(), argThat(request -> expectedBase64.equals(request.imageBase64())));
  }

  @Test
  void uploadShouldRejectNonImageContentType() {
    GatewayApi gatewayApi = Mockito.mock(GatewayApi.class);
    FrontendImageUploadService service = new FrontendImageUploadService(gatewayApi, 1024 * 1024);
    MockMultipartFile file =
        new MockMultipartFile(
            FILE_PARAM_NAME, "a.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));

    assertThrows(
        IllegalArgumentException.class,
        () -> service.uploadToMyCollection(file, COOKIE_HEADER, AUTHORIZATION_HEADER));
  }

  @Test
  void uploadShouldRejectLargeFile() {
    GatewayApi gatewayApi = Mockito.mock(GatewayApi.class);
    FrontendImageUploadService service = new FrontendImageUploadService(gatewayApi, 2);
    MockMultipartFile file =
        new MockMultipartFile(
            FILE_PARAM_NAME, "a.png", "image/png", "abcd".getBytes(StandardCharsets.UTF_8));

    assertThrows(
        IllegalArgumentException.class,
        () -> service.uploadToMyCollection(file, COOKIE_HEADER, AUTHORIZATION_HEADER));
  }

  @Test
  void uploadShouldRejectEmptyFile() {
    GatewayApi gatewayApi = Mockito.mock(GatewayApi.class);
    FrontendImageUploadService service = new FrontendImageUploadService(gatewayApi, 1024 * 1024);
    MockMultipartFile file = new MockMultipartFile(FILE_PARAM_NAME, new byte[0]);

    assertThrows(
        IllegalArgumentException.class,
        () -> service.uploadToMyCollection(file, COOKIE_HEADER, AUTHORIZATION_HEADER));
  }
}
