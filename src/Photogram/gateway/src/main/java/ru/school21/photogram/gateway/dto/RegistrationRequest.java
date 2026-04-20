package ru.school21.photogram.gateway.dto;

import jakarta.validation.constraints.NotBlank;

/** User registration body. */
public record RegistrationRequest(
    @NotBlank(message = "username is required") String username,
    @NotBlank(message = "password is required") String password) {}
