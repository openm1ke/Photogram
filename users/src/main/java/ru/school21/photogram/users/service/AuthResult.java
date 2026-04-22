package ru.school21.photogram.users.service;

import java.util.UUID;

/** Authorization data result. */
public record AuthResult(UUID userId, String token) {}
