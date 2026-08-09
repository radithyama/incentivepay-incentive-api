package com.incentivepay.api.service;

import com.incentivepay.api.domain.DisbursementStatus;

public class IllegalStateTransitionException extends RuntimeException {

    public IllegalStateTransitionException(DisbursementStatus from, DisbursementStatus to) {
        super("Cannot transition disbursement from " + from + " to " + to);
    }
}
