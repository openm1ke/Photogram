package ru.school21.photogram.users.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.school21.photogram.users.entity.UserCollectionEntity;

/** Repository for user collections. */
public interface UserCollectionRepository extends JpaRepository<UserCollectionEntity, UUID> {}
