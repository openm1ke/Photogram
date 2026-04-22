package ru.school21.photogram.frontend.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Image mutation payload containing image id. */
public record ImageMutationRequest(
    @JsonProperty("image_id") @NotBlank(message = "image_id is required") String imageId) {}
