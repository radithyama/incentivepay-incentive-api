package com.incentivepay.api.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A single incoming fact (a sale, a referral, a manual bonus grant) that gets
 * evaluated against an {@link IncentiveRule} to produce a {@link Disbursement}.
 * {@code externalEventId} is the idempotency key: re-importing the same source
 * row (bulk re-upload or a re-run of a failed batch) must never create a second event.
 */
@Entity
@Table(name = "incentive_events")
public class IncentiveEvent {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true)
    private String externalEventId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private Participant participant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id", nullable = false)
    private IncentiveRule rule;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private Instant occurredAt;

    @Column(nullable = false, updatable = false)
    private Instant importedAt = Instant.now();

    /** Set when this event came from a Spring Batch bulk-import run; null for manual entry. */
    private Long batchJobExecutionId;

    protected IncentiveEvent() {
        // JPA
    }

    public IncentiveEvent(String externalEventId, Participant participant, IncentiveRule rule,
                           String eventType, BigDecimal amount, Instant occurredAt, Long batchJobExecutionId) {
        this.externalEventId = externalEventId;
        this.participant = participant;
        this.rule = rule;
        this.eventType = eventType;
        this.amount = amount;
        this.occurredAt = occurredAt;
        this.batchJobExecutionId = batchJobExecutionId;
    }

    public UUID getId() {
        return id;
    }

    public String getExternalEventId() {
        return externalEventId;
    }

    public Participant getParticipant() {
        return participant;
    }

    public IncentiveRule getRule() {
        return rule;
    }

    public String getEventType() {
        return eventType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getImportedAt() {
        return importedAt;
    }

    public Long getBatchJobExecutionId() {
        return batchJobExecutionId;
    }
}
