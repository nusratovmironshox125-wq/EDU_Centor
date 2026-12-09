-- Price overrides per group from a period on (ADR 0006). Without a tariff the course monthly price is used.
CREATE TABLE tariffs
(
    id            UUID PRIMARY KEY,
    group_id      UUID           NOT NULL,
    monthly_price NUMERIC(14, 2) NOT NULL CHECK (monthly_price >= 0),
    valid_from    VARCHAR(7)     NOT NULL,
    note          VARCHAR(500),
    created_by    UUID,
    version       BIGINT         NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ    NOT NULL,
    updated_at    TIMESTAMPTZ    NOT NULL,
    CONSTRAINT uq_tariffs_group_period UNIQUE (group_id, valid_from)
);

CREATE TABLE discounts
(
    id          UUID PRIMARY KEY,
    student_id  UUID          NOT NULL,
    type        VARCHAR(20)   NOT NULL,
    percent     NUMERIC(5, 2) NOT NULL CHECK (percent > 0 AND percent <= 100),
    valid_from  DATE          NOT NULL,
    valid_until DATE,
    note        VARCHAR(500),
    created_by  UUID,
    version     BIGINT        NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_discounts_student ON discounts (student_id);

CREATE TABLE charges
(
    id              UUID PRIMARY KEY,
    enrollment_id   UUID           NOT NULL,
    student_id      UUID           NOT NULL,
    group_id        UUID           NOT NULL,
    period          VARCHAR(7)     NOT NULL,
    base_amount     NUMERIC(14, 2) NOT NULL,
    discount_amount NUMERIC(14, 2) NOT NULL,
    amount          NUMERIC(14, 2) NOT NULL CHECK (amount >= 0),
    paid_amount     NUMERIC(14, 2) NOT NULL DEFAULT 0,
    due_date        DATE           NOT NULL,
    frozen          BOOLEAN        NOT NULL DEFAULT FALSE,
    status          VARCHAR(20)    NOT NULL,
    version         BIGINT         NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL,
    updated_at      TIMESTAMPTZ    NOT NULL,
    CONSTRAINT uq_charges_enrollment_period UNIQUE (enrollment_id, period)
);

CREATE INDEX idx_charges_student ON charges (student_id, period);
CREATE INDEX idx_charges_group ON charges (group_id, period);

CREATE TABLE payments
(
    id               UUID PRIMARY KEY,
    student_id       UUID           NOT NULL,
    amount           NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    unallocated      NUMERIC(14, 2) NOT NULL DEFAULT 0,
    method           VARCHAR(20)    NOT NULL,
    paid_at          TIMESTAMPTZ    NOT NULL,
    received_by      UUID,
    idempotency_key  VARCHAR(100)   NOT NULL,
    request_hash     VARCHAR(64)    NOT NULL,
    note             VARCHAR(500),
    created_at       TIMESTAMPTZ    NOT NULL,
    updated_at       TIMESTAMPTZ    NOT NULL,
    CONSTRAINT uq_payments_idempotency_key UNIQUE (idempotency_key)
);

CREATE INDEX idx_payments_student ON payments (student_id, paid_at);
CREATE INDEX idx_payments_credit ON payments (student_id) WHERE unallocated > 0;

CREATE TABLE payment_allocations
(
    id         UUID PRIMARY KEY,
    payment_id UUID           NOT NULL REFERENCES payments (id),
    charge_id  UUID           NOT NULL REFERENCES charges (id),
    amount     NUMERIC(14, 2) NOT NULL CHECK (amount > 0),
    created_at TIMESTAMPTZ    NOT NULL,
    updated_at TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_payment_allocations_payment ON payment_allocations (payment_id);
CREATE INDEX idx_payment_allocations_charge ON payment_allocations (charge_id);
