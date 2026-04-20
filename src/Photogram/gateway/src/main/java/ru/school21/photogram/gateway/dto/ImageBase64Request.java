package ru.school21.photogram.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Request for uploading image to own collection through gateway. */
public record ImageBase64Request(
    @JsonProperty("image_base64") @NotBlank(message = "image_base64 is required")
        String imageBase64) {}
