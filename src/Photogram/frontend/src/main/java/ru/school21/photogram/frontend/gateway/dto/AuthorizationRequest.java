package ru.school21.photogram.frontend.gateway.dto;

import jakarta.validation.constraints.NotBlank;

/** Authorization request payload. */
public record AuthorizationRequest(@NotBlank String username, @NotBlank String password) {}
