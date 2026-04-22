package ru.school21.photogram.frontend.gateway.dto;

import jakarta.validation.constraints.NotBlank;

/** Registration request payload. */
public record RegistrationRequest(@NotBlank String username, @NotBlank String password) {}
