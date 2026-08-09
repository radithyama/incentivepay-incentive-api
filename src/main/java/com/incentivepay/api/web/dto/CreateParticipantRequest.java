package com.incentivepay.api.web.dto;

import com.incentivepay.api.domain.ParticipantType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateParticipantRequest(
        @NotBlank String externalRef,
        @NotBlank String displayName,
        @NotBlank @Email String email,
        @NotNull ParticipantType type
) {
}
