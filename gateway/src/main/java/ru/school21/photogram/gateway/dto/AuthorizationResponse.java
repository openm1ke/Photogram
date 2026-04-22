package ru.school21.photogram.gateway.dto;

import java.util.UUID;

/** Authorization result body. */
public record AuthorizationResponse(UUID userId, String token) {}
