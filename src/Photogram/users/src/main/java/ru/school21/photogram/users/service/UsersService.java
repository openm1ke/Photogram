package ru.school21.photogram.users.service;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.school21.photogram.users.dto.UserCollectionResponse;
import ru.school21.photogram.users.dto.UserSummaryResponse;
import ru.school21.photogram.users.entity.UserCollectionEntity;
import ru.school21.photogram.users.entity.UserEntity;
import ru.school21.photogram.users.error.BadRequestException;
import ru.school21.photogram.users.error.ConflictException;
import ru.school21.photogram.users.error.NotFoundException;
import ru.school21.photogram.users.repository.UserCollectionRepository;
import ru.school21.photogram.users.repository.UserRepository;

/** Business logic for user collection and user listing. */
@RequiredArgsConstructor
@Service
public class UsersService {
  private final UserRepository userRepository;
  private final UserCollectionRepository userCollectionRepository;

  /** Adds image id to user collection. */
  @Transactional
  public UserCollectionResponse addImageToCollection(UUID userId, String imageId) {
    UserEntity user = getExistingUser(userId);
    UserCollectionEntity collection = getExistingCollection(user.getCollectionId());
    if (collection.getImageIds().contains(imageId)) {
      throw new ConflictException("Image already exists in collection");
    }
    collection.getImageIds().add(imageId);
    userCollectionRepository.save(collection);
    return toCollectionResponse(user, collection);
  }

  /** Removes image id from user collection. */
  @Transactional
  public UserCollectionResponse removeImageFromCollection(UUID userId, String imageId) {
    UserEntity user = getExistingUser(userId);
    UserCollectionEntity collection = getExistingCollection(user.getCollectionId());
    if (!collection.getImageIds().contains(imageId)) {
      throw new ConflictException("Image does not exist in collection");
    }
    collection.getImageIds().remove(imageId);
    userCollectionRepository.save(collection);
    return toCollectionResponse(user, collection);
  }

  /** Returns collection for existing user. */
  public UserCollectionResponse getUserCollection(UUID userId) {
    UserEntity user = getExistingUser(userId);
    UserCollectionEntity collection = getExistingCollection(user.getCollectionId());
    return toCollectionResponse(user, collection);
  }

  /** Returns users page with offset semantics. */
  public List<UserSummaryResponse> getUsers(int limit, int skip) {
    if (limit <= 0) {
      throw new BadRequestException("limit must be greater than 0");
    }
    if (skip < 0) {
      throw new BadRequestException("skip must be greater than or equal to 0");
    }
    return userRepository.findUsersPage(limit, skip).stream().map(this::toSummaryResponse).toList();
  }

  private UserEntity getExistingUser(UUID userId) {
    return userRepository
        .findById(userId)
        .orElseThrow(() -> new NotFoundException("User not found: " + userId));
  }

  private UserCollectionEntity getExistingCollection(UUID collectionId) {
    return userCollectionRepository
        .findById(collectionId)
        .orElseThrow(() -> new NotFoundException("Collection not found: " + collectionId));
  }

  private UserSummaryResponse toSummaryResponse(UserEntity userEntity) {
    return new UserSummaryResponse(
        userEntity.getId(), userEntity.getUsername(), userEntity.getCollectionId());
  }

  private UserCollectionResponse toCollectionResponse(
      UserEntity userEntity, UserCollectionEntity collectionEntity) {
    return new UserCollectionResponse(
        userEntity.getId(),
        collectionEntity.getId(),
        collectionEntity.getImageIds().stream().toList());
  }
}
