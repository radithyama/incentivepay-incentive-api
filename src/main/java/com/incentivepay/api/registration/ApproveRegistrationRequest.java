package com.incentivepay.api.registration;

import jakarta.validation.constraints.NotBlank;

public record ApproveRegistrationRequest(@NotBlank String role) {
}
