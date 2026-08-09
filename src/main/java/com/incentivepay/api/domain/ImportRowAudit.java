package com.incentivepay.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * One row's fate from a bulk-import run: this is the receipt behind the
 * "rows processed/skipped/failed, with reasons" requirement (PRD 6.1/8) -
 * Spring Batch's own BATCH_STEP_EXECUTION table has the aggregate counts,
 * but not per-row business reasons like "participant not found".
 */
@Entity
@Table(name = "import_row_audits")
public class ImportRowAudit {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private Long jobExecutionId;

    private String externalEventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ImportRowOutcome outcome;

    private String reason;

    @Column(nullable = false, updatable = false)
    private Instant recordedAt = Instant.now();

    protected ImportRowAudit() {
        // JPA
    }

    public ImportRowAudit(Long jobExecutionId, String externalEventId, ImportRowOutcome outcome, String reason) {
        this.jobExecutionId = jobExecutionId;
        this.externalEventId = externalEventId;
        this.outcome = outcome;
        this.reason = reason;
    }

    public UUID getId() {
        return id;
    }

    public Long getJobExecutionId() {
        return jobExecutionId;
    }

    public String getExternalEventId() {
        return externalEventId;
    }

    public ImportRowOutcome getOutcome() {
        return outcome;
    }

    public String getReason() {
        return reason;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
