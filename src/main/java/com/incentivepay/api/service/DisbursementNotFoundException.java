package com.incentivepay.api.service;

import java.util.UUID;

public class DisbursementNotFoundException extends RuntimeException {

    public DisbursementNotFoundException(UUID id) {
        super("Disbursement not found: " + id);
    }
}
