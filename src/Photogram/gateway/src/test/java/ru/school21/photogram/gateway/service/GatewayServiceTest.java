package ru.school21.photogram.gateway.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
import ru.school21.photogram.gateway.client.CommentsClient;
import ru.school21.photogram.gateway.client.ImagesClient;
import ru.school21.photogram.gateway.client.UsersClient;
import ru.school21.photogram.gateway.dto.CommentResponse;
import ru.school21.photogram.gateway.dto.ImageResponse;
import ru.school21.photogram.gateway.dto.UserCollectionResponse;
import ru.school21.photogram.gateway.dto.UserSummaryResponse;

@SuppressWarnings("PMD")
class GatewayServiceTest {
  private GatewayService gatewayService;
  private UsersClient usersClient;
  private ImagesClient imagesClient;
  private CommentsClient commentsClient;
  private AuthContextService authContextService;
  private ReadResilienceService readResilienceService;
  private HttpServletRequest request;

  @BeforeEach
  void setUp() {
    usersClient = Mockito.mock(UsersClient.class);
    imagesClient = Mockito.mock(ImagesClient.class);
    commentsClient = Mockito.mock(CommentsClient.class);
    authContextService = Mockito.mock(AuthContextService.class);
    readResilienceService = Mockito.mock(ReadResilienceService.class);
    when(readResilienceService.executeRead(anyString(), any(), any()))
        .thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(2)).get());
    request = Mockito.mock(HttpServletRequest.class);
    gatewayService =
        new GatewayService(
            usersClient, imagesClient, commentsClient, authContextService, readResilienceService);
  }

  @Test
  void addImageToMyCollectionShouldCallImagesThenUsers() {
    UUID userId = UUID.randomUUID();
    when(authContextService.resolveAuthorizedUserId(request)).thenReturn(userId);
    when(imagesClient.addImage(Mockito.any()))
        .thenReturn(new ImageResponse("img-1", userId, "b64"));
    UserCollectionResponse expected =
        new UserCollectionResponse(userId, UUID.randomUUID(), List.of("img-1"));
    when(usersClient.addImageToCollection(userId, "img-1", request)).thenReturn(expected);

    UserCollectionResponse actual = gatewayService.addImageToMyCollection("b64", request);

    assertEquals(expected, actual);
    InOrder inOrder = inOrder(authContextService, imagesClient, usersClient);
    inOrder.verify(authContextService).resolveAuthorizedUserId(request);
    inOrder.verify(imagesClient).addImage(Mockito.any());
    inOrder.verify(usersClient).addImageToCollection(userId, "img-1", request);
  }

  @Test
  void removeImageFromMyCollectionShouldCallUsersThenImages() {
    UUID userId = UUID.randomUUID();
    when(authContextService.resolveAuthorizedUserId(request)).thenReturn(userId);
    UserCollectionResponse expected =
        new UserCollectionResponse(userId, UUID.randomUUID(), List.of());
    when(usersClient.removeImageFromCollection(userId, "img-1", request)).thenReturn(expected);

    UserCollectionResponse actual = gatewayService.removeImageFromMyCollection("img-1", request);

    assertEquals(expected, actual);
    InOrder inOrder = inOrder(authContextService, usersClient, imagesClient);
    inOrder.verify(authContextService).resolveAuthorizedUserId(request);
    inOrder.verify(usersClient).removeImageFromCollection(userId, "img-1", request);
    inOrder.verify(imagesClient).deleteImage("img-1");
  }

  @Test
  void addImageToMyCollectionShouldRollbackImageWhenUsersUpdateFails() {
    UUID userId = UUID.randomUUID();
    when(authContextService.resolveAuthorizedUserId(request)).thenReturn(userId);
    when(imagesClient.addImage(Mockito.any()))
        .thenReturn(new ImageResponse("img-rollback", userId, "b64"));
    when(usersClient.addImageToCollection(userId, "img-rollback", request))
        .thenThrow(new ResourceAccessException("users unavailable"));

    assertThrows(
        ResourceAccessException.class, () -> gatewayService.addImageToMyCollection("b64", request));

    verify(imagesClient).deleteImage("img-rollback");
  }

  @Test
  void removeImageFromMyCollectionShouldRollbackCollectionWhenImageDeleteFails() {
    UUID userId = UUID.randomUUID();
    when(authContextService.resolveAuthorizedUserId(request)).thenReturn(userId);
    UserCollectionResponse expected =
        new UserCollectionResponse(userId, UUID.randomUUID(), List.of());
    when(usersClient.removeImageFromCollection(userId, "img-1", request)).thenReturn(expected);
    Mockito.doThrow(new ResourceAccessException("images unavailable"))
        .when(imagesClient)
        .deleteImage("img-1");

    assertThrows(
        ResourceAccessException.class,
        () -> gatewayService.removeImageFromMyCollection("img-1", request));

    verify(usersClient).addImageToCollection(userId, "img-1", request);
  }

  @Test
  void addCommentShouldCheckImageExistenceThenAddComment() {
    UUID userId = UUID.randomUUID();
    when(authContextService.resolveAuthorizedUserId(request)).thenReturn(userId);
    when(imagesClient.getImage("img-1")).thenReturn(new ImageResponse("img-1", userId, "b64"));
    CommentResponse expected =
        new CommentResponse(UUID.randomUUID(), "img-1", userId, "hello", Instant.now());
    when(commentsClient.addComment("img-1", "hello", userId)).thenReturn(expected);

    CommentResponse actual = gatewayService.addComment("img-1", "hello", request);

    assertEquals(expected, actual);
    verify(imagesClient).getImage("img-1");
    verify(commentsClient).addComment("img-1", "hello", userId);
  }

  @Test
  void deleteOwnCommentShouldThrowForbiddenForDifferentUser() {
    UUID authorizedUserId = UUID.randomUUID();
    when(authContextService.resolveAuthorizedUserId(request)).thenReturn(authorizedUserId);
    when(commentsClient.getComment(
            "img-1", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")))
        .thenReturn(
            new CommentResponse(
                UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
                "img-1",
                UUID.randomUUID(),
                "text",
                Instant.now()));

    ResponseStatusException exception =
        assertThrows(
            ResponseStatusException.class,
            () ->
                gatewayService.deleteOwnComment(
                    "img-1", UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"), request));
    assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
  }

  @Test
  void deleteOwnCommentShouldDeleteForAuthor() {
    UUID userId = UUID.randomUUID();
    UUID commentId = UUID.randomUUID();
    when(authContextService.resolveAuthorizedUserId(request)).thenReturn(userId);
    when(commentsClient.getComment("img-1", commentId))
        .thenReturn(new CommentResponse(commentId, "img-1", userId, "text", Instant.now()));

    gatewayService.deleteOwnComment("img-1", commentId, request);

    verify(commentsClient).deleteComment("img-1", commentId);
  }

  @Test
  void getUsersAndCollectionShouldDelegate() {
    UUID userId = UUID.randomUUID();
    when(usersClient.getUsers(10, 0))
        .thenReturn(List.of(new UserSummaryResponse(userId, "alice", UUID.randomUUID())));
    when(usersClient.getUserCollection(userId))
        .thenReturn(new UserCollectionResponse(userId, UUID.randomUUID(), List.of()));

    gatewayService.getUsers(10, 0);
    gatewayService.getUserCollection(userId);
    when(imagesClient.getImage("img-1")).thenReturn(new ImageResponse("img-1", userId, "b64"));
    when(commentsClient.getComments("img-1"))
        .thenReturn(
            List.of(
                new CommentResponse(UUID.randomUUID(), "img-1", userId, "hello", Instant.now())));
    gatewayService.getImage("img-1");
    gatewayService.getComments("img-1");

    verify(usersClient).getUsers(10, 0);
    verify(usersClient).getUserCollection(userId);
    verify(imagesClient).getImage("img-1");
    verify(commentsClient).getComments("img-1");
  }
}
