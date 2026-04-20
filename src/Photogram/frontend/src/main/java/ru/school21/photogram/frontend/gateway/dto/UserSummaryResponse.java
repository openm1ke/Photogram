package ru.school21.photogram.frontend.gateway.dto;

import java.util.UUID;

/** Users page row payload. */
public record UserSummaryResponse(UUID userId, String username, UUID collectionId) {}
