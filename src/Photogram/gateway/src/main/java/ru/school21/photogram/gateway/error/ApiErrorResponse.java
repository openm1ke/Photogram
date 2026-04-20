package ru.school21.photogram.gateway.error;

import java.time.Instant;

/** Error payload for REST responses. */
public record ApiErrorResponse(Instant timestamp, int status, String error, String message) {}
