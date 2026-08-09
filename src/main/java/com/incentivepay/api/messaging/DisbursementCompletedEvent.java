package com.incentivepay.api.messaging;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Published to the "disbursement.completed" Kafka topic once a disbursement
 * has cleared the (simulated) payment rail. Consumed by ledger-service (for
 * the append-only reconciliation record) and notification-service (for the
 * payout notice).
 */
public record DisbursementCompletedEvent(
        UUID disbursementId,
        String participantExternalRef,
        BigDecimal amount,
        String currency,
        Instant disbursedAt,
        String paymentRailConfirmationId
) {
}
