package ru.school21.photogram.frontend.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Image create payload for gateway /users/me/collections. */
public record ImageBase64Request(
    @JsonProperty("image_base64") @NotBlank(message = "image_base64 is required")
        String imageBase64) {}
