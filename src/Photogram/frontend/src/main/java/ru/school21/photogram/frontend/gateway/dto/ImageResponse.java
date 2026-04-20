package ru.school21.photogram.frontend.gateway.dto;

import java.util.UUID;

/** Image payload with owner and base64 content. */
public record ImageResponse(String imageId, UUID userId, String imageBase64) {}
