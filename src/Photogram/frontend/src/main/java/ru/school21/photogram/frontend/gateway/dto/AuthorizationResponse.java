package ru.school21.photogram.frontend.gateway.dto;

import java.util.UUID;

/** Authorization response payload. */
public record AuthorizationResponse(UUID userId, String token) {}
