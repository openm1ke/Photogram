package ru.school21.photogram.users.dto;

import java.util.UUID;

/** Registration result body. */
public record UserRegistrationResponse(UUID userId, String username, UUID collectionId) {}
