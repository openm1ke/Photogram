package ru.school21.photogram.users.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Authorized user session. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "auth_sessions")
public class AuthSessionEntity {
  @Id private String token;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;
}
