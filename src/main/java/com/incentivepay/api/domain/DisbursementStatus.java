package com.incentivepay.api.domain;

/**
 * Lifecycle of a computed {@link Disbursement}. Valid transitions are
 * enforced by {@code com.incentivepay.api.service.DisbursementStateMachine},
 * not by this enum itself, so the rules live in one place.
 */
public enum DisbursementStatus {
    PENDING_APPROVAL,
    APPROVED,
    REJECTED,
    DISBURSED,
    FAILED
}
