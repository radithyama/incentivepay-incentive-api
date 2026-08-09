package com.incentivepay.api.web.dto;

import com.incentivepay.api.domain.Participant;
import com.incentivepay.api.domain.ParticipantType;

import java.util.UUID;

public record ParticipantResponse(UUID id, String externalRef, String displayName, String email,
                                   ParticipantType type, boolean active) {
    public static ParticipantResponse from(Participant p) {
        return new ParticipantResponse(p.getId(), p.getExternalRef(), p.getDisplayName(), p.getEmail(), p.getType(), p.isActive());
    }
}
