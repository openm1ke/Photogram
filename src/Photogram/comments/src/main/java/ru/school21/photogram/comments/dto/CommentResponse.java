package ru.school21.photogram.comments.dto;

import java.time.Instant;
import java.util.UUID;

/** Comment payload with author information. */
public record CommentResponse(
    UUID commentId, String imageId, UUID userId, String commentText, Instant createdAt) {}
