package ru.school21.photogram.gateway.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/** Request for adding/removing image from collection. */
public record ImageMutationRequest(
    @JsonProperty("image_id") @NotBlank(message = "image_id is required") String imageId) {}
