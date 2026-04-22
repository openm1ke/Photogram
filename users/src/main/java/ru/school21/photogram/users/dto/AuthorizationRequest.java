package ru.school21.photogram.users.dto;

import jakarta.validation.constraints.NotBlank;

/** Authorization credentials body. */
public record AuthorizationRequest(
    @NotBlank(message = "username is required") String username,
    @NotBlank(message = "password is required") String password) {}
