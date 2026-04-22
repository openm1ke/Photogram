package ru.school21.photogram.images.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Request for adding image. */
public record ImageCreateRequest(
    @JsonProperty("image_base64") @NotBlank(message = "image_base64 is required")
        String imageBase64,
    @JsonProperty("user_id") @NotNull(message = "user_id is required") UUID userId) {}
