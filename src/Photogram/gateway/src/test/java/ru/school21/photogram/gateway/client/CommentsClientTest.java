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

@SuppressWarnings("PMD")
class CommentsClientTest {
  private static final String BASE_URL = "http://comments.local";
  private static final String IMAGE_ID = "img-1";

  private MockRestServiceServer server;
  private CommentsClient commentsClient;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    commentsClient = new CommentsClient(builder.baseUrl(BASE_URL).build());
  }

  @Test
  void shouldProxyCommentOperations() {
    UUID userId = UUID.randomUUID();
    UUID commentId = UUID.randomUUID();

    String oneCommentJson =
        "{\"commentId\":\""
            + commentId
            + "\",\"imageId\":\""
            + IMAGE_ID
            + "\",\"userId\":\""
            + userId
            + "\",\"commentText\":\"hello\"}";

    server
        .expect(requestTo(BASE_URL + "/images/" + IMAGE_ID + "/comments"))
        .andExpect(method(HttpMethod.POST))
        .andRespond(withSuccess(oneCommentJson, MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/images/" + IMAGE_ID + "/comments"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess("[" + oneCommentJson + "]", MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/images/" + IMAGE_ID + "/comments/" + commentId))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess(oneCommentJson, MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/images/" + IMAGE_ID + "/comments/" + commentId))
        .andExpect(method(HttpMethod.DELETE))
        .andRespond(withSuccess());
    server
        .expect(requestTo(BASE_URL + "/healthcheck"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess());

    assertEquals(commentId, commentsClient.addComment(IMAGE_ID, "hello", userId).commentId());
    assertEquals(1, commentsClient.getComments(IMAGE_ID).size());
    assertEquals(commentId, commentsClient.getComment(IMAGE_ID, commentId).commentId());
    commentsClient.deleteComment(IMAGE_ID, commentId);
    commentsClient.healthcheck();
    server.verify();
  }
}
