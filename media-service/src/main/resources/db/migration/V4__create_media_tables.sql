-- Lesson materials (FR-15).
CREATE TABLE materials
(
    id           UUID PRIMARY KEY,
    group_id     UUID         NOT NULL,
    lesson_id    UUID,
    title        VARCHAR(200) NOT NULL,
    file_key     VARCHAR(500) NOT NULL,
    file_name    VARCHAR(255) NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    size_bytes   BIGINT       NOT NULL CHECK (size_bytes > 0),
    uploaded_by  UUID         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_materials_group ON materials (group_id, created_at DESC);

-- Videos: an uploaded file or a YouTube/Vimeo link (FR-16).
CREATE TABLE videos
(
    id           UUID PRIMARY KEY,
    group_id     UUID         NOT NULL,
    lesson_id    UUID,
    title        VARCHAR(200) NOT NULL,
    source       VARCHAR(20)  NOT NULL,
    file_key     VARCHAR(500),
    content_type VARCHAR(150),
    size_bytes   BIGINT,
    external_url VARCHAR(1000),
    duration_sec INT CHECK (duration_sec > 0),
    status       VARCHAR(20)  NOT NULL,
    uploaded_by  UUID         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    updated_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_videos_source CHECK (
        (source = 'UPLOAD' AND file_key IS NOT NULL AND external_url IS NULL)
            OR (source = 'EXTERNAL_URL' AND external_url IS NOT NULL AND file_key IS NULL))
);

CREATE INDEX idx_videos_group ON videos (group_id, created_at DESC);

-- Watch progress of a student, written by the minute flush from the Redis buffer (BR-11).
CREATE TABLE video_progress
(
    id                  UUID PRIMARY KEY,
    video_id            UUID          NOT NULL REFERENCES videos (id) ON DELETE CASCADE,
    student_id          UUID          NOT NULL,
    last_position_sec   INT           NOT NULL CHECK (last_position_sec >= 0),
    duration_sec        INT,
    max_watched_percent NUMERIC(5, 2) NOT NULL DEFAULT 0,
    completed           BOOLEAN       NOT NULL DEFAULT FALSE,
    completed_at        TIMESTAMPTZ,
    last_watched_at     TIMESTAMPTZ   NOT NULL,
    -- Day (in the center's zone) of the last video.watched event: at most one per student and video per day.
    last_event_date     DATE,
    created_at          TIMESTAMPTZ   NOT NULL,
    updated_at          TIMESTAMPTZ   NOT NULL,
    CONSTRAINT uq_video_progress UNIQUE (video_id, student_id)
);

CREATE INDEX idx_video_progress_student ON video_progress (student_id);

-- Viewers per minute of a video (drop-off chart).
CREATE TABLE video_watch_buckets
(
    video_id     UUID NOT NULL REFERENCES videos (id) ON DELETE CASCADE,
    minute_index INT  NOT NULL CHECK (minute_index >= 0),
    viewers      INT  NOT NULL DEFAULT 0,
    PRIMARY KEY (video_id, minute_index)
);

-- Which minutes a student was already counted for, so a rewatch does not count twice (ADR 0007).
CREATE TABLE video_minute_views
(
    video_id     UUID NOT NULL REFERENCES videos (id) ON DELETE CASCADE,
    student_id   UUID NOT NULL,
    minute_index INT  NOT NULL,
    PRIMARY KEY (video_id, student_id, minute_index)
);
