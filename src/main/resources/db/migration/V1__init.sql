CREATE TABLE participants (
    id             UUID PRIMARY KEY,
    external_ref   VARCHAR(255) NOT NULL UNIQUE,
    display_name   VARCHAR(255) NOT NULL,
    email          VARCHAR(255) NOT NULL,
    type           VARCHAR(20)  NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL
);

CREATE TABLE incentive_rules (
    id              UUID PRIMARY KEY,
    name            VARCHAR(255)  NOT NULL,
    type            VARCHAR(20)   NOT NULL,
    applies_to      VARCHAR(10)   NOT NULL,
    flat_amount     NUMERIC(19,2),
    percentage      NUMERIC(9,6),
    effective_from  DATE          NOT NULL,
    effective_to    DATE,
    active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ   NOT NULL
);

CREATE TABLE incentive_rule_tiers (
    rule_id          UUID           NOT NULL REFERENCES incentive_rules(id) ON DELETE CASCADE,
    tier_order       INT            NOT NULL,
    tier_min_amount  NUMERIC(19,2)  NOT NULL,
    tier_max_amount  NUMERIC(19,2),
    tier_rate        NUMERIC(9,6)   NOT NULL,
    PRIMARY KEY (rule_id, tier_order)
);

CREATE TABLE incentive_events (
    id                      UUID PRIMARY KEY,
    external_event_id       VARCHAR(255) NOT NULL UNIQUE,
    participant_id          UUID         NOT NULL REFERENCES participants(id),
    rule_id                 UUID         NOT NULL REFERENCES incentive_rules(id),
    event_type              VARCHAR(50)  NOT NULL,
    amount                  NUMERIC(19,2) NOT NULL,
    occurred_at             TIMESTAMPTZ  NOT NULL,
    imported_at             TIMESTAMPTZ  NOT NULL,
    batch_job_execution_id  BIGINT
);

CREATE INDEX idx_incentive_events_participant ON incentive_events(participant_id);

CREATE TABLE disbursements (
    id                  UUID PRIMARY KEY,
    incentive_event_id  UUID          NOT NULL UNIQUE REFERENCES incentive_events(id),
    computed_amount     NUMERIC(19,2) NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    approved_by         VARCHAR(255),
    approved_at         TIMESTAMPTZ,
    rejection_reason    TEXT,
    created_at          TIMESTAMPTZ   NOT NULL,
    updated_at          TIMESTAMPTZ   NOT NULL,
    version             BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX idx_disbursements_status ON disbursements(status);

CREATE TABLE import_row_audits (
    id                 UUID PRIMARY KEY,
    job_execution_id   BIGINT       NOT NULL,
    external_event_id  VARCHAR(255),
    outcome            VARCHAR(20)  NOT NULL,
    reason             TEXT,
    recorded_at        TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_import_row_audits_job ON import_row_audits(job_execution_id);
