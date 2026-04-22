package ru.school21.photogram.gateway.dto;

import java.util.UUID;

/** Image payload with owner information. */
public record ImageResponse(String imageId, UUID userId, String imageBase64) {}
