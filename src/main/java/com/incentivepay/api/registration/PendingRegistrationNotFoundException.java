package com.incentivepay.api.registration;

public class PendingRegistrationNotFoundException extends RuntimeException {

    public PendingRegistrationNotFoundException(String id) {
        super("No pending registration: " + id);
    }
}
