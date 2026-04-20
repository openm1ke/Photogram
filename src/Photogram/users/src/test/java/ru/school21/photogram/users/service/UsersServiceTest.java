package ru.school21.photogram.users.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.school21.photogram.users.entity.UserCollectionEntity;
import ru.school21.photogram.users.entity.UserEntity;
import ru.school21.photogram.users.error.BadRequestException;
import ru.school21.photogram.users.error.ConflictException;
import ru.school21.photogram.users.error.NotFoundException;
import ru.school21.photogram.users.repository.UserCollectionRepository;
import ru.school21.photogram.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UsersServiceTest {
  private static final String IMAGE_ID = "image-1";

  @Mock private UserRepository userRepository;
  @Mock private UserCollectionRepository userCollectionRepository;

  @InjectMocks private UsersService usersService;

  @Test
  void addImageShouldFailWhenImageAlreadyExists() {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();
    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setCollectionId(collectionId);

    UserCollectionEntity collection = new UserCollectionEntity();
    collection.setId(collectionId);
    Set<String> imageIds = new java.util.LinkedHashSet<>();
    imageIds.add(IMAGE_ID);
    collection.setImageIds(imageIds);

    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    when(userCollectionRepository.findById(collectionId)).thenReturn(Optional.of(collection));

    assertThrows(
        ConflictException.class,
        () -> usersService.addImageToCollection(userId, IMAGE_ID),
        "Add image must fail for duplicate image id");
  }

  @Test
  void removeImageShouldFailWhenImageAbsent() {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();
    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setCollectionId(collectionId);

    UserCollectionEntity collection = new UserCollectionEntity();
    collection.setId(collectionId);

    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    when(userCollectionRepository.findById(collectionId)).thenReturn(Optional.of(collection));

    assertThrows(
        ConflictException.class,
        () -> usersService.removeImageFromCollection(userId, "missing-image"),
        "Remove image must fail for missing image id");
  }

  @Test
  void getUsersShouldApplyLimit() {
    UserEntity first = new UserEntity();
    first.setId(UUID.randomUUID());
    first.setUsername("alice");
    first.setCollectionId(UUID.randomUUID());

    UserEntity second = new UserEntity();
    second.setId(UUID.randomUUID());
    second.setUsername("bob");
    second.setCollectionId(UUID.randomUUID());

    when(userRepository.findUsersPage(1, 1)).thenReturn(java.util.List.of(second));

    assertEquals(1, usersService.getUsers(1, 1).size(), "Result size must match limit");
  }

  @Test
  void getUsersShouldApplySkip() {
    UserEntity first = new UserEntity();
    first.setId(UUID.randomUUID());
    first.setUsername("alice");
    first.setCollectionId(UUID.randomUUID());

    UserEntity second = new UserEntity();
    second.setId(UUID.randomUUID());
    second.setUsername("bob");
    second.setCollectionId(UUID.randomUUID());

    when(userRepository.findUsersPage(1, 1)).thenReturn(java.util.List.of(second));

    assertEquals(
        "bob",
        usersService.getUsers(1, 1).getFirst().username(),
        "Skip must move list window to second user");
  }

  @Test
  void getUserCollectionShouldReturnCollectionForExistingUser() {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();

    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setCollectionId(collectionId);

    UserCollectionEntity collection = new UserCollectionEntity();
    collection.setId(collectionId);
    collection.setImageIds(Set.of("img-1"));

    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    when(userCollectionRepository.findById(collectionId)).thenReturn(Optional.of(collection));

    assertEquals(
        collectionId,
        usersService.getUserCollection(userId).collectionId(),
        "Collection id should match persisted collection");
  }

  @Test
  void getUsersShouldFailForInvalidLimit() {
    assertThrows(
        BadRequestException.class,
        () -> usersService.getUsers(0, 0),
        "Limit less than one should fail");
  }

  @Test
  void getUsersShouldFailForNegativeSkip() {
    assertThrows(
        BadRequestException.class,
        () -> usersService.getUsers(10, -1),
        "Negative skip should fail");
  }

  @Test
  void addImageShouldFailWhenUserMissing() {
    UUID userId = UUID.randomUUID();
    when(userRepository.findById(userId)).thenReturn(Optional.empty());

    assertThrows(
        NotFoundException.class,
        () -> usersService.addImageToCollection(userId, IMAGE_ID),
        "Add image must fail when user is missing");
  }

  @Test
  void addImageShouldFailWhenCollectionMissing() {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();
    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setCollectionId(collectionId);
    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    when(userCollectionRepository.findById(collectionId)).thenReturn(Optional.empty());

    assertThrows(
        NotFoundException.class,
        () -> usersService.addImageToCollection(userId, IMAGE_ID),
        "Add image must fail when collection is missing");
  }

  @Test
  void addImageShouldReturnUpdatedCollectionWhenImageIsNew() {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();
    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setCollectionId(collectionId);

    UserCollectionEntity collection = new UserCollectionEntity();
    collection.setId(collectionId);
    collection.setImageIds(new java.util.LinkedHashSet<>());

    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    when(userCollectionRepository.findById(collectionId)).thenReturn(Optional.of(collection));

    assertEquals(
        1,
        usersService.addImageToCollection(userId, IMAGE_ID).imageIds().size(),
        "Add image should persist new image id");
  }

  @Test
  void removeImageShouldReturnUpdatedCollectionWhenImageExists() {
    UUID userId = UUID.randomUUID();
    UUID collectionId = UUID.randomUUID();
    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setCollectionId(collectionId);

    UserCollectionEntity collection = new UserCollectionEntity();
    collection.setId(collectionId);
    collection.setImageIds(new java.util.LinkedHashSet<>(java.util.List.of(IMAGE_ID)));

    when(userRepository.findById(userId)).thenReturn(Optional.of(user));
    when(userCollectionRepository.findById(collectionId)).thenReturn(Optional.of(collection));

    assertEquals(
        0,
        usersService.removeImageFromCollection(userId, IMAGE_ID).imageIds().size(),
        "Remove image should delete existing image id");
  }

  @Test
  void getUserCollectionShouldFailWhenUserMissing() {
    UUID userId = UUID.randomUUID();
    when(userRepository.findById(userId)).thenReturn(Optional.empty());

    assertThrows(
        NotFoundException.class,
        () -> usersService.getUserCollection(userId),
        "Collection request should fail when user is missing");
  }
}
