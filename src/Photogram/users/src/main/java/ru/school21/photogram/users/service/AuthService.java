package ru.school21.photogram.users.service;

import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.school21.photogram.users.dto.RegistrationRequest;
import ru.school21.photogram.users.dto.UserRegistrationResponse;
import ru.school21.photogram.users.entity.AuthSessionEntity;
import ru.school21.photogram.users.entity.UserCollectionEntity;
import ru.school21.photogram.users.entity.UserEntity;
import ru.school21.photogram.users.error.ConflictException;
import ru.school21.photogram.users.error.UnauthorizedException;
import ru.school21.photogram.users.repository.AuthSessionRepository;
import ru.school21.photogram.users.repository.UserCollectionRepository;
import ru.school21.photogram.users.repository.UserRepository;

/** Authorization and registration business logic. */
@RequiredArgsConstructor
@Service
public class AuthService {
  private final UserRepository userRepository;
  private final UserCollectionRepository userCollectionRepository;
  private final AuthSessionRepository authSessionRepository;

  /** Registers new user and creates empty collection for them. */
  @Transactional
  public UserRegistrationResponse register(RegistrationRequest request) {
    if (userRepository.existsByUsernameIgnoreCase(request.username())) {
      throw new ConflictException("Username is already taken");
    }
    UUID collectionId = UUID.randomUUID();
    UserCollectionEntity collection = new UserCollectionEntity();
    collection.setId(collectionId);
    userCollectionRepository.save(collection);

    UUID userId = UUID.randomUUID();
    UserEntity user = new UserEntity();
    user.setId(userId);
    user.setUsername(request.username().trim());
    user.setPassword(request.password());
    user.setCollectionId(collectionId);
    userRepository.save(user);

    return new UserRegistrationResponse(userId, user.getUsername(), collectionId);
  }

  /** Authorizes by username/password and creates persistent session token. */
  @Transactional
  public AuthResult authorize(String username, String password) {
    UserEntity user =
        userRepository
            .findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));
    if (!user.getPassword().equals(password)) {
      throw new UnauthorizedException("Invalid credentials");
    }

    AuthSessionEntity session = new AuthSessionEntity();
    session.setToken(UUID.randomUUID().toString());
    session.setUserId(user.getId());
    session.setCreatedAt(Instant.now());
    authSessionRepository.save(session);
    return new AuthResult(user.getId(), session.getToken());
  }

  /** Returns authorized user id for existing token. */
  public UUID getAuthorizedUserId(String token) {
    AuthSessionEntity session =
        authSessionRepository
            .findById(token)
            .orElseThrow(() -> new UnauthorizedException("Unauthorized"));
    return session.getUserId();
  }

  /** Checks if token exists in active sessions. */
  public boolean isAuthorized(String token) {
    return authSessionRepository.existsById(token);
  }
}
