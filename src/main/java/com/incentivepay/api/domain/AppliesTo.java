package com.incentivepay.api.domain;

/**
 * Which participant type a rule is eligible for. BOTH matches either
 * {@link ParticipantType#EMPLOYEE} or {@link ParticipantType#PARTNER}.
 */
public enum AppliesTo {
    EMPLOYEE,
    PARTNER,
    BOTH;

    public boolean matches(ParticipantType participantType) {
        return this == BOTH || this.name().equals(participantType.name());
    }
}
