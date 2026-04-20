package ru.school21.photogram.gateway.dto;

import java.util.UUID;

/** Registration result body. */
public record UserRegistrationResponse(UUID userId, String username, UUID collectionId) {}
