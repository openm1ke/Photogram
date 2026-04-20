package ru.school21.photogram.gateway.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import ru.school21.photogram.gateway.dto.ImageCreateRequest;

@SuppressWarnings("PMD")
class ImagesClientTest {
  private static final String BASE_URL = "http://images.local";

  private MockRestServiceServer server;
  private ImagesClient imagesClient;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    imagesClient = new ImagesClient(builder.baseUrl(BASE_URL).build());
  }

  @Test
  void shouldProxyImageOperations() {
    UUID userId = UUID.randomUUID();
    String imageJson =
        "{\"imageId\":\"img-1\",\"userId\":\"" + userId + "\",\"imageBase64\":\"b64\"}";

    server
        .expect(requestTo(BASE_URL + "/images"))
        .andExpect(method(HttpMethod.POST))
        .andRespond(withSuccess(imageJson, MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/images/img-1"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(imageJson, MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/images/img-1"))
        .andExpect(method(HttpMethod.DELETE))
        .andRespond(withSuccess());
    server
        .expect(requestTo(BASE_URL + "/healthcheck"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess());

    assertEquals("img-1", imagesClient.addImage(new ImageCreateRequest("b64", userId)).imageId());
    assertEquals("img-1", imagesClient.getImage("img-1").imageId());
    imagesClient.deleteImage("img-1");
    imagesClient.healthcheck();
    server.verify();
  }
}
