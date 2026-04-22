package ru.school21.photogram.gateway.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import ru.school21.photogram.gateway.dto.AuthorizationRequest;
import ru.school21.photogram.gateway.dto.RegistrationRequest;

@SuppressWarnings("PMD")
class UsersClientTest {
  private static final String BASE_URL = "http://users.local";

  private MockRestServiceServer server;
  private AuthHeaderProvider authHeaderProvider;
  private UsersClient usersClient;

  @BeforeEach
  void setUp() {
    RestClient.Builder builder = RestClient.builder();
    server = MockRestServiceServer.bindTo(builder).build();
    authHeaderProvider = Mockito.mock(AuthHeaderProvider.class);
    usersClient = new UsersClient(builder.baseUrl(BASE_URL).build(), authHeaderProvider);
  }

  @Test
  void shouldProxyRegistrationAndAuthorization() {
    server
        .expect(requestTo(BASE_URL + "/registration"))
        .andExpect(method(HttpMethod.POST))
        .andRespond(
            withSuccess(
                "{\"userId\":\"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa\",\"username\":\"alice\","
                    + "\"collectionId\":\"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb\"}",
                MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/authorization"))
        .andExpect(method(HttpMethod.POST))
        .andRespond(
            withSuccess(
                "{\"userId\":\"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa\",\"token\":\"token\"}",
                MediaType.APPLICATION_JSON));

    assertEquals(
        "alice", usersClient.register(new RegistrationRequest("alice", "secret")).username());
    assertEquals(
        "token",
        usersClient.authorize(new AuthorizationRequest("alice", "secret")).getBody().token());
    server.verify();
  }

  @Test
  void shouldProxyAuthCheckAndCollectionMethods() {
    final UUID userId = UUID.randomUUID();
    HttpHeaders headers = new HttpHeaders();
    headers.set("Authorization", "Bearer token");
    headers.set("Cookie", "auth-token=token");

    HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
    when(authHeaderProvider.fromRequest(request)).thenReturn(headers);

    server
        .expect(requestTo(BASE_URL + "/authorization"))
        .andExpect(method(HttpMethod.GET))
        .andExpect(header("Authorization", "Bearer token"))
        .andExpect(header("Cookie", "auth-token=token"))
        .andRespond(withSuccess());
    server
        .expect(requestTo(BASE_URL + "/authorization/me"))
        .andExpect(method(HttpMethod.GET))
        .andExpect(header("Authorization", "Bearer token"))
        .andExpect(header("Cookie", "auth-token=token"))
        .andRespond(
            withSuccess(
                "{\"userId\":\"" + userId + "\",\"token\":\"token\"}", MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/users/" + userId + "/collections"))
        .andExpect(method(HttpMethod.POST))
        .andExpect(header("Authorization", "Bearer token"))
        .andRespond(
            withSuccess(
                "{\"userId\":\""
                    + userId
                    + "\",\"collectionId\":\"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb\","
                    + "\"imageIds\":[\"img-1\"]}",
                MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/users/" + userId + "/collections"))
        .andExpect(method(HttpMethod.DELETE))
        .andRespond(
            withSuccess(
                "{\"userId\":\""
                    + userId
                    + "\",\"collectionId\":\"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb\","
                    + "\"imageIds\":[]}",
                MediaType.APPLICATION_JSON));

    usersClient.checkAuthorization(request);
    assertEquals(userId, usersClient.getAuthorizedUser(request).userId());
    assertEquals(1, usersClient.addImageToCollection(userId, "img-1", request).imageIds().size());
    assertEquals(
        0, usersClient.removeImageFromCollection(userId, "img-1", request).imageIds().size());
    server.verify();
  }

  @Test
  void shouldProxyReadMethods() {
    UUID userId = UUID.randomUUID();
    server
        .expect(requestTo(BASE_URL + "/users/" + userId + "/collections"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(
            withSuccess(
                "{\"userId\":\""
                    + userId
                    + "\",\"collectionId\":\"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb\","
                    + "\"imageIds\":[\"img-1\"]}",
                MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/users?limit=10&skip=0"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(
            withSuccess(
                "[{\"userId\":\""
                    + userId
                    + "\",\"username\":\"alice\","
                    + "\"collectionId\":\"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb\"}]",
                MediaType.APPLICATION_JSON));
    server
        .expect(requestTo(BASE_URL + "/healthcheck"))
        .andExpect(method(HttpMethod.GET))
        .andRespond(withSuccess());

    assertEquals(userId, usersClient.getUserCollection(userId).userId());
    assertEquals("alice", usersClient.getUsers(10, 0).getFirst().username());
    usersClient.healthcheck();
    server.verify();
  }
}
