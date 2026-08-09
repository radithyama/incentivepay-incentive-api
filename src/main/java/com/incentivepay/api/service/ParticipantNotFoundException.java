package com.incentivepay.api.service;

public class ParticipantNotFoundException extends RuntimeException {

    public ParticipantNotFoundException(String externalRef) {
        super("Participant not found: " + externalRef);
    }
}
