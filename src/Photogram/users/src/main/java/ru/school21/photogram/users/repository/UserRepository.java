package ru.school21.photogram.users.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.school21.photogram.users.entity.UserEntity;

/** Repository for users. */
public interface UserRepository extends JpaRepository<UserEntity, UUID> {
  /** Checks if user with username exists. */
  boolean existsByUsernameIgnoreCase(String username);

  /** Finds user by username. */
  Optional<UserEntity> findByUsernameIgnoreCase(String username);

  /** Returns users page sorted by username with limit/offset semantics. */
  @Query(
      value = "select * from users order by lower(username) limit :limit offset :skip",
      nativeQuery = true)
  java.util.List<UserEntity> findUsersPage(@Param("limit") int limit, @Param("skip") int skip);
}
