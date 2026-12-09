-- Facts taken from events. Aggregates are recomputed from them, so a repeated or late event can not
-- break a total (ADR 0008).

CREATE TABLE attendance_records
(
    attendance_id UUID PRIMARY KEY,
    student_id    UUID        NOT NULL,
    group_id      UUID        NOT NULL,
    lesson_id     UUID        NOT NULL,
    lesson_date   DATE        NOT NULL,
    status        VARCHAR(10) NOT NULL,
    event_at      TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_attendance_records_student ON attendance_records (student_id, group_id, lesson_date);
CREATE INDEX idx_attendance_records_group ON attendance_records (group_id, lesson_date);

CREATE TABLE grade_records
(
    grade_id      UUID PRIMARY KEY,
    student_id    UUID          NOT NULL,
    group_id      UUID          NOT NULL,
    component     VARCHAR(20)   NOT NULL,
    source_type   VARCHAR(20)   NOT NULL,
    source_id     UUID,
    value_percent NUMERIC(5, 2) NOT NULL,
    first_at      TIMESTAMPTZ   NOT NULL,
    event_at      TIMESTAMPTZ   NOT NULL
);

CREATE INDEX idx_grade_records_student ON grade_records (student_id, group_id, first_at);

CREATE TABLE assignment_refs
(
    assignment_id UUID PRIMARY KEY,
    group_id      UUID         NOT NULL,
    title         VARCHAR(200) NOT NULL,
    type          VARCHAR(10)  NOT NULL,
    deadline      TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_assignment_refs_group ON assignment_refs (group_id, deadline);

CREATE TABLE submission_records
(
    assignment_id   UUID        NOT NULL,
    student_id      UUID        NOT NULL,
    first_submitted TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (assignment_id, student_id)
);

CREATE TABLE video_completions
(
    video_id     UUID        NOT NULL,
    student_id   UUID        NOT NULL,
    group_id     UUID        NOT NULL,
    completed_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (video_id, student_id)
);

-- Aggregates read by dashboards (NFR-12).

CREATE TABLE attendance_stats
(
    student_id         UUID          NOT NULL,
    group_id           UUID          NOT NULL,
    total              INT           NOT NULL,
    present            INT           NOT NULL,
    late               INT           NOT NULL,
    absent             INT           NOT NULL,
    consecutive_absent INT           NOT NULL,
    percent            NUMERIC(5, 2),
    updated_at         TIMESTAMPTZ   NOT NULL,
    PRIMARY KEY (student_id, group_id)
);

CREATE INDEX idx_attendance_stats_group ON attendance_stats (group_id);

CREATE TABLE grade_stats
(
    student_id  UUID          NOT NULL,
    group_id    UUID          NOT NULL,
    average     NUMERIC(5, 2),
    count       INT           NOT NULL,
    last_values JSONB         NOT NULL,
    -- Average of the last grades minus the average of the ones before, in percentage points.
    trend       NUMERIC(6, 2),
    updated_at  TIMESTAMPTZ   NOT NULL,
    PRIMARY KEY (student_id, group_id)
);

CREATE INDEX idx_grade_stats_group ON grade_stats (group_id);

CREATE TABLE payment_status_view
(
    charge_id    UUID           PRIMARY KEY,
    student_id   UUID           NOT NULL,
    group_id     UUID           NOT NULL,
    period       VARCHAR(7)     NOT NULL,
    status       VARCHAR(10)    NOT NULL,
    amount       NUMERIC(14, 2) NOT NULL,
    debt_amount  NUMERIC(14, 2) NOT NULL,
    overdue_days INT            NOT NULL,
    due_date     DATE           NOT NULL,
    event_at     TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_payment_status_view_student ON payment_status_view (student_id, group_id, period);
CREATE INDEX idx_payment_status_view_period ON payment_status_view (period, status);

CREATE TABLE video_engagement
(
    student_id      UUID        NOT NULL,
    group_id        UUID        NOT NULL,
    last_watched_at TIMESTAMPTZ,
    completed_count INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (student_id, group_id)
);

CREATE INDEX idx_video_engagement_group ON video_engagement (group_id);

CREATE TABLE risk_scores
(
    id            UUID PRIMARY KEY,
    student_id    UUID        NOT NULL,
    group_id      UUID        NOT NULL,
    week          DATE        NOT NULL,
    score         INT         NOT NULL CHECK (score BETWEEN 0 AND 100),
    level         VARCHAR(10) NOT NULL,
    reasons       JSONB       NOT NULL,
    calculated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_risk_scores UNIQUE (student_id, group_id, week)
);

CREATE INDEX idx_risk_scores_week ON risk_scores (week, level);
