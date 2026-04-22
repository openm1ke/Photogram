package ru.school21.photogram.users;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import ru.school21.photogram.users.entity.UserCollectionEntity;
import ru.school21.photogram.users.entity.UserEntity;
import ru.school21.photogram.users.repository.UserCollectionRepository;
import ru.school21.photogram.users.repository.UserRepository;

@SpringBootTest
@ActiveProfiles("local")
class UsersPersistenceIntegrationTest {
  @Autowired private UserRepository userRepository;
  @Autowired private UserCollectionRepository userCollectionRepository;

  @Test
  void shouldPersistUserWithCollectionAndImages() {
    UUID collectionId = UUID.randomUUID();
    UserCollectionEntity collection = new UserCollectionEntity();
    collection.setId(collectionId);
    Set<String> imageIds = new java.util.LinkedHashSet<>();
    imageIds.add("img-1");
    imageIds.add("img-2");
    collection.setImageIds(imageIds);
    userCollectionRepository.save(collection);

    UUID userId = UUID.randomUUID();
    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setUsername("integration-user");
    user.setPassword("secret");
    user.setCollectionId(collectionId);
    userRepository.save(user);

    Optional<UserEntity> persistedUser = userRepository.findById(userId);
    Optional<UserCollectionEntity> persistedCollection =
        userCollectionRepository.findById(collectionId);

    persistedUser.orElseThrow(() -> new IllegalStateException("Persisted user should exist"));
    assertEquals(
        2,
        persistedCollection.orElseThrow().getImageIds().size(),
        "Persisted collection should contain two image ids");
  }
}
