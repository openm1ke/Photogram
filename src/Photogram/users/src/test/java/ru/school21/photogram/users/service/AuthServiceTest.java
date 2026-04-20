package ru.school21.photogram.users.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.school21.photogram.users.dto.RegistrationRequest;
import ru.school21.photogram.users.entity.UserEntity;
import ru.school21.photogram.users.error.ConflictException;
import ru.school21.photogram.users.error.UnauthorizedException;
import ru.school21.photogram.users.repository.AuthSessionRepository;
import ru.school21.photogram.users.repository.UserCollectionRepository;
import ru.school21.photogram.users.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
  private static final String ALICE = "alice";
  private static final String SECRET = "secret";
  private static final String TOKEN = "token";

  @Mock private UserRepository userRepository;
  @Mock private UserCollectionRepository userCollectionRepository;
  @Mock private AuthSessionRepository authSessionRepository;

  @InjectMocks private AuthService authService;

  @Test
  void registerShouldFailWhenUsernameExists() {
    when(userRepository.existsByUsernameIgnoreCase(ALICE)).thenReturn(true);

    assertThrows(
        ConflictException.class,
        () -> authService.register(new RegistrationRequest(ALICE, "pwd")),
        "Register must fail for duplicate username");
  }

  @Test
  void registerShouldCreateUserAndCollection() {
    when(userRepository.existsByUsernameIgnoreCase(ALICE)).thenReturn(false);

    var result = authService.register(new RegistrationRequest(ALICE, SECRET));

    assertEquals(ALICE, result.username(), "Register response should contain created username");
  }

  @Test
  void authorizeShouldFailForWrongPassword() {
    UserEntity user = new UserEntity();
    user.setId(UUID.randomUUID());
    user.setUsername(ALICE);
    user.setPassword("right");
    when(userRepository.findByUsernameIgnoreCase(ALICE)).thenReturn(Optional.of(user));

    assertThrows(
        UnauthorizedException.class,
        () -> authService.authorize(ALICE, "wrong"),
        "Authorize must fail for wrong password");
  }

  @Test
  void authorizeShouldFailForMissingUser() {
    when(userRepository.findByUsernameIgnoreCase(ALICE)).thenReturn(Optional.empty());

    assertThrows(
        UnauthorizedException.class,
        () -> authService.authorize(ALICE, SECRET),
        "Authorize must fail when user does not exist");
  }

  @Test
  void authorizeShouldCreateSessionAndReturnToken() {
    UserEntity user = new UserEntity();
    UUID userId = UUID.randomUUID();
    user.setId(userId);
    user.setUsername(ALICE);
    user.setPassword(SECRET);
    when(userRepository.findByUsernameIgnoreCase(ALICE)).thenReturn(Optional.of(user));

    AuthResult result = authService.authorize(ALICE, SECRET);

    assertEquals(userId, result.userId(), "Authorized user id must match expected id");
  }

  @Test
  void getAuthorizedUserIdShouldReturnIdForExistingToken() {
    UUID userId = UUID.randomUUID();
    ru.school21.photogram.users.entity.AuthSessionEntity session =
        new ru.school21.photogram.users.entity.AuthSessionEntity();
    session.setToken(TOKEN);
    session.setUserId(userId);
    session.setCreatedAt(java.time.Instant.now());
    when(authSessionRepository.findById(TOKEN)).thenReturn(Optional.of(session));

    UUID result = authService.getAuthorizedUserId(TOKEN);

    assertEquals(userId, result, "Service should return user id for valid token");
  }

  @Test
  void getAuthorizedUserIdShouldFailForMissingToken() {
    when(authSessionRepository.findById(TOKEN)).thenReturn(Optional.empty());

    assertThrows(
        UnauthorizedException.class,
        () -> authService.getAuthorizedUserId(TOKEN),
        "Service should reject missing token");
  }

  @Test
  void isAuthorizedShouldReturnTrueWhenTokenExists() {
    when(authSessionRepository.existsById(TOKEN)).thenReturn(true);

    assertTrue(authService.isAuthorized(TOKEN), "Token existence should return true");
  }

  @Test
  void authorizeShouldPersistSessionExactlyOnce() {
    UserEntity user = new UserEntity();
    user.setId(UUID.randomUUID());
    user.setUsername(ALICE);
    user.setPassword(SECRET);
    when(userRepository.findByUsernameIgnoreCase(ALICE)).thenReturn(Optional.of(user));

    authService.authorize(ALICE, SECRET);

    org.mockito.Mockito.verify(authSessionRepository, org.mockito.Mockito.times(1)).save(any());
  }
}
