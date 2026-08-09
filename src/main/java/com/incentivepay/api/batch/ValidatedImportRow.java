package com.incentivepay.api.batch;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ValidatedImportRow(
        String externalEventId,
        String participantExternalRef,
        UUID ruleId,
        String eventType,
        BigDecimal amount,
        Instant occurredAt
) {
}
