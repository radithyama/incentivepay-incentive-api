package com.incentivepay.api.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Size(min = 3, max = 64) String username,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 1, max = 128) String displayName,
        @NotBlank @Size(min = 8, max = 128) String password,
        @NotBlank String requestedRole
) {
}
