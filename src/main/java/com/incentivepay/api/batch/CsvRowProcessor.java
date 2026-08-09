package com.incentivepay.api.batch;

import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;

/** Structural validation only (types parse, required fields present). Business validation happens in the writer. */
@Component
public class CsvRowProcessor implements ItemProcessor<CsvIncentiveEventRow, ValidatedImportRow> {

    @Override
    public ValidatedImportRow process(CsvIncentiveEventRow row) {
        String externalEventId = blankToNull(row.getExternalEventId());
        require(externalEventId != null, externalEventId, "externalEventId is required");
        require(blankToNull(row.getParticipantId()) != null, externalEventId, "participantId is required");
        require(blankToNull(row.getEventType()) != null, externalEventId, "eventType is required");

        UUID ruleId;
        try {
            ruleId = UUID.fromString(row.getRuleId().trim());
        } catch (Exception e) {
            throw new RowValidationException(externalEventId, "ruleId is not a valid UUID: " + row.getRuleId());
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(row.getAmount().trim());
        } catch (Exception e) {
            throw new RowValidationException(externalEventId, "amount is not a valid number: " + row.getAmount());
        }
        if (amount.signum() <= 0) {
            throw new RowValidationException(externalEventId, "amount must be positive: " + amount);
        }

        Instant occurredAt;
        String rawOccurredAt = blankToNull(row.getOccurredAt());
        if (rawOccurredAt == null) {
            occurredAt = Instant.now();
        } else {
            try {
                occurredAt = Instant.parse(rawOccurredAt.trim());
            } catch (DateTimeParseException e) {
                throw new RowValidationException(externalEventId, "occurredAt is not ISO-8601: " + rawOccurredAt);
            }
        }

        return new ValidatedImportRow(externalEventId, row.getParticipantId().trim(), ruleId,
                row.getEventType().trim(), amount, occurredAt);
    }

    private void require(boolean condition, String externalEventId, String message) {
        if (!condition) {
            throw new RowValidationException(externalEventId, message);
        }
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }
}
