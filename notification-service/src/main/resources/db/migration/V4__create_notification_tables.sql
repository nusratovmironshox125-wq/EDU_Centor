-- Telegram chat of a user, linked with a one-time code (FR-22).
CREATE TABLE telegram_links
(
    user_id         UUID PRIMARY KEY,
    chat_id         BIGINT UNIQUE,
    link_code       VARCHAR(16) UNIQUE,
    code_expires_at TIMESTAMPTZ,
    linked_at       TIMESTAMPTZ,
    created_at      TIMESTAMPTZ NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL
);

-- One message to one user over one channel. In-app messages are the list shown in the app.
CREATE TABLE notifications
(
    id         UUID PRIMARY KEY,
    user_id    UUID         NOT NULL,
    channel    VARCHAR(10)  NOT NULL,
    type       VARCHAR(30)  NOT NULL,
    title      VARCHAR(200) NOT NULL,
    body       TEXT         NOT NULL,
    status     VARCHAR(10)  NOT NULL,
    error      VARCHAR(500),
    sent_at    TIMESTAMPTZ,
    read_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_notifications_user ON notifications (user_id, channel, created_at DESC);
CREATE INDEX idx_notifications_status ON notifications (status, created_at);
