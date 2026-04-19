package ru.school21.photogram.users.dto;

import java.util.UUID;

/** Authorization result body. */
public record AuthorizationResponse(UUID userId, String token) {}
