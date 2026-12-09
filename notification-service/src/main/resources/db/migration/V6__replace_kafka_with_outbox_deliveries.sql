-- Kafka is replaced by direct delivery (ADR 0012): the outbox relay sends every event to each receiving service
-- over HTTP (OpenFeign). One row per (event, receiver) keeps that receiver's progress, retries and errors.
CREATE TABLE outbox_deliveries
(
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id        UUID          NOT NULL REFERENCES outbox_events (id),
    target_service  VARCHAR(64)   NOT NULL,
    status          VARCHAR(16)   NOT NULL,
    attempts        INTEGER       NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ   NOT NULL,
    last_error      VARCHAR(1000),
    created_at      TIMESTAMPTZ   NOT NULL,
    sent_at         TIMESTAMPTZ,
    CONSTRAINT uq_outbox_deliveries_event_target UNIQUE (event_id, target_service),
    CONSTRAINT ck_outbox_deliveries_status CHECK (status IN ('PENDING', 'SENT', 'FAILED'))
);

-- The relay reads the pending rows of each receiver in id order.
CREATE INDEX idx_outbox_deliveries_pending ON outbox_deliveries (target_service, id) WHERE status = 'PENDING';

-- Events that never reached Kafka (for example when no broker was running) are delivered now, oldest first.
-- Same routing as EventRoutes / docs/events.md.
INSERT INTO outbox_deliveries (event_id, target_service, status, attempts, next_attempt_at, created_at)
SELECT e.id, r.target_service, 'PENDING', 0, now(), e.created_at
FROM outbox_events e
         JOIN (VALUES ('edu.user', 'academic-service'),
                      ('edu.user', 'learning-service'),
                      ('edu.user', 'media-service'),
                      ('edu.user', 'billing-service'),
                      ('edu.user', 'insight-service'),
                      ('edu.user', 'notification-service'),
                      ('edu.group', 'learning-service'),
                      ('edu.group', 'media-service'),
                      ('edu.group', 'billing-service'),
                      ('edu.group', 'insight-service'),
                      ('edu.group', 'notification-service'),
                      ('edu.enrollment', 'learning-service'),
                      ('edu.enrollment', 'media-service'),
                      ('edu.enrollment', 'billing-service'),
                      ('edu.enrollment', 'insight-service'),
                      ('edu.enrollment', 'notification-service'),
                      ('edu.attendance', 'insight-service'),
                      ('edu.attendance', 'notification-service'),
                      ('edu.learning', 'insight-service'),
                      ('edu.learning', 'notification-service'),
                      ('edu.billing', 'insight-service'),
                      ('edu.billing', 'notification-service'),
                      ('edu.video', 'insight-service'),
                      ('edu.insight', 'notification-service')) AS r (topic, target_service)
              ON r.topic = e.topic
WHERE e.published_at IS NULL
ORDER BY e.created_at, e.id, r.target_service;

-- Delivery state lives in outbox_deliveries now.
DROP INDEX idx_outbox_events_unpublished;
ALTER TABLE outbox_events DROP COLUMN published_at;
