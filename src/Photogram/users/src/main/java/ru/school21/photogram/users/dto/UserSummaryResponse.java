package ru.school21.photogram.users.dto;

import java.util.UUID;

/** Public user info. */
public record UserSummaryResponse(UUID userId, String username, UUID collectionId) {}
