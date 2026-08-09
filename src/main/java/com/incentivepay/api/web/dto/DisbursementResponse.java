package com.incentivepay.api.web.dto;

import com.incentivepay.api.domain.Disbursement;
import com.incentivepay.api.domain.DisbursementStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record DisbursementResponse(
        UUID id,
        UUID incentiveEventId,
        String participantExternalRef,
        BigDecimal computedAmount,
        DisbursementStatus status,
        String approvedBy,
        Instant approvedAt,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt
) {
    public static DisbursementResponse from(Disbursement d) {
        return new DisbursementResponse(
                d.getId(),
                d.getIncentiveEvent().getId(),
                d.getIncentiveEvent().getParticipant().getExternalRef(),
                d.getComputedAmount(),
                d.getStatus(),
                d.getApprovedBy(),
                d.getApprovedAt(),
                d.getRejectionReason(),
                d.getCreatedAt(),
                d.getUpdatedAt()
        );
    }
}
