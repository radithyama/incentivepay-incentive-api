package com.incentivepay.api.batch;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvRowProcessorTest {

    private final CsvRowProcessor processor = new CsvRowProcessor();

    private CsvIncentiveEventRow validRow() {
        CsvIncentiveEventRow row = new CsvIncentiveEventRow();
        row.setParticipantId("EMP-1");
        row.setRuleId(UUID.randomUUID().toString());
        row.setEventType("SALE");
        row.setAmount("1500.50");
        row.setExternalEventId("evt-1");
        return row;
    }

    @Test
    void parsesAValidRow() {
        ValidatedImportRow result = processor.process(validRow());

        assertThat(result.externalEventId()).isEqualTo("evt-1");
        assertThat(result.participantExternalRef()).isEqualTo("EMP-1");
        assertThat(result.amount()).isEqualByComparingTo("1500.50");
    }

    @Test
    void defaultsOccurredAtToNowWhenMissing() {
        CsvIncentiveEventRow row = validRow();
        row.setOccurredAt(null);

        ValidatedImportRow result = processor.process(row);

        assertThat(result.occurredAt()).isCloseTo(Instant.now(), org.assertj.core.api.Assertions.within(5, java.time.temporal.ChronoUnit.SECONDS));
    }

    @Test
    void rejectsMissingExternalEventId() {
        CsvIncentiveEventRow row = validRow();
        row.setExternalEventId("  ");

        assertThatThrownBy(() -> processor.process(row)).isInstanceOf(RowValidationException.class);
    }

    @Test
    void rejectsMalformedRuleId() {
        CsvIncentiveEventRow row = validRow();
        row.setRuleId("not-a-uuid");

        assertThatThrownBy(() -> processor.process(row))
                .isInstanceOf(RowValidationException.class)
                .hasMessageContaining("ruleId");
    }

    @Test
    void rejectsNonNumericAmount() {
        CsvIncentiveEventRow row = validRow();
        row.setAmount("not-a-number");

        assertThatThrownBy(() -> processor.process(row))
                .isInstanceOf(RowValidationException.class)
                .hasMessageContaining("amount");
    }

    @Test
    void rejectsNonPositiveAmount() {
        CsvIncentiveEventRow row = validRow();
        row.setAmount("0");

        assertThatThrownBy(() -> processor.process(row))
                .isInstanceOf(RowValidationException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void preservesExternalEventIdOnValidationFailureForAuditing() {
        CsvIncentiveEventRow row = validRow();
        row.setAmount("bogus");

        try {
            processor.process(row);
        } catch (RowValidationException e) {
            assertThat(e.getExternalEventId()).isEqualTo("evt-1");
            return;
        }
        throw new AssertionError("Expected RowValidationException");
    }
}
