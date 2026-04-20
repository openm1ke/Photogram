package ru.school21.photogram.frontend.gateway.dto;

import java.util.UUID;

/** Comment payload. */
public record CommentResponse(UUID commentId, String imageId, UUID userId, String commentText) {}
