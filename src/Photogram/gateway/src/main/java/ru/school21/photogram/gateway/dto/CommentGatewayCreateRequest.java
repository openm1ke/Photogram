package ru.school21.photogram.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Request for adding comment through gateway. */
public record CommentGatewayCreateRequest(
    @JsonProperty("comment_text") @NotBlank(message = "comment_text is required")
        String commentText) {}
