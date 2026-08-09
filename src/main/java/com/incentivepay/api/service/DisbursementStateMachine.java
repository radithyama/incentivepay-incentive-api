package com.incentivepay.api.service;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.incentivepay.api.domain.DisbursementStatus.APPROVED;
import static com.incentivepay.api.domain.DisbursementStatus.DISBURSED;
import static com.incentivepay.api.domain.DisbursementStatus.FAILED;
import static com.incentivepay.api.domain.DisbursementStatus.PENDING_APPROVAL;
import static com.incentivepay.api.domain.DisbursementStatus.REJECTED;

/**
 * The single source of truth for which {@link DisbursementStatus} transitions
 * are legal. Auto-approval and manual approval both land in APPROVED; only
 * how they got there differs (see IncentiveEventService).
 */
@Component
public class DisbursementStateMachine {

    private static final Map<DisbursementStatus, Set<DisbursementStatus>> TRANSITIONS = new EnumMap<>(DisbursementStatus.class);

    static {
        TRANSITIONS.put(PENDING_APPROVAL, EnumSet.of(APPROVED, REJECTED));
        TRANSITIONS.put(APPROVED, EnumSet.of(DISBURSED, FAILED));
        TRANSITIONS.put(FAILED, EnumSet.of(DISBURSED, FAILED));
        TRANSITIONS.put(REJECTED, EnumSet.noneOf(DisbursementStatus.class));
        TRANSITIONS.put(DISBURSED, EnumSet.noneOf(DisbursementStatus.class));
    }

    public void transition(Disbursement disbursement, DisbursementStatus newStatus) {
        DisbursementStatus current = disbursement.getStatus();
        Set<DisbursementStatus> allowed = TRANSITIONS.getOrDefault(current, EnumSet.noneOf(DisbursementStatus.class));
        if (!allowed.contains(newStatus)) {
            throw new IllegalStateTransitionException(current, newStatus);
        }
        disbursement.applyTransition(newStatus);
    }

    public boolean canTransition(DisbursementStatus from, DisbursementStatus to) {
        return TRANSITIONS.getOrDefault(from, EnumSet.noneOf(DisbursementStatus.class)).contains(to);
    }
}
