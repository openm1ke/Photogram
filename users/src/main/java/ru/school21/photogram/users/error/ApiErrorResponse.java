package ru.school21.photogram.users.error;

import java.time.Instant;

/** Unified API error body. */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message) {}
