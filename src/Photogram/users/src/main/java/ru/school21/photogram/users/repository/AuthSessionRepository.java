package ru.school21.photogram.users.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.school21.photogram.users.entity.AuthSessionEntity;

/** Repository for auth sessions. */
public interface AuthSessionRepository extends JpaRepository<AuthSessionEntity, String> {}
