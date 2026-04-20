package ru.school21.photogram.frontend.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Comment create payload. */
public record CommentGatewayCreateRequest(
    @JsonProperty("comment_text") @NotBlank(message = "comment_text is required")
        String commentText) {}
