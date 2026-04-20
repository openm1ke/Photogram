package ru.school21.photogram.frontend.gateway.dto;

import java.util.UUID;

/** Registration response payload. */
public record UserRegistrationResponse(UUID userId, UUID collectionId) {}
