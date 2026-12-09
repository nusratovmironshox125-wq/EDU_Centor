CREATE TABLE subjects
(
    id          UUID PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(1000),
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    created_by  UUID,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_subjects_name UNIQUE (name)
);

CREATE TABLE grading_schemes
(
    id         UUID PRIMARY KEY,
    code       VARCHAR(20)  NOT NULL,
    name       VARCHAR(100) NOT NULL,
    config     JSONB        NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    created_by UUID,
    version    BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_grading_schemes_name UNIQUE (name),
    CONSTRAINT ck_grading_schemes_code CHECK (code IN ('POINTS_100', 'FIVE_SCALE', 'CEFR', 'PASS_FAIL'))
);

CREATE TABLE courses
(
    id                UUID PRIMARY KEY,
    subject_id        UUID           NOT NULL REFERENCES subjects (id),
    name              VARCHAR(150)   NOT NULL,
    grading_scheme_id UUID           NOT NULL REFERENCES grading_schemes (id),
    weights           JSONB          NOT NULL,
    monthly_price     NUMERIC(14, 2) NOT NULL,
    created_at        TIMESTAMPTZ    NOT NULL,
    updated_at        TIMESTAMPTZ    NOT NULL,
    created_by        UUID,
    version           BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT ck_courses_price CHECK (monthly_price >= 0)
);

CREATE INDEX idx_courses_subject ON courses (subject_id);

CREATE TABLE groups
(
    id             UUID PRIMARY KEY,
    course_id      UUID         NOT NULL REFERENCES courses (id),
    teacher_id     UUID         NOT NULL,
    name           VARCHAR(100) NOT NULL,
    room           VARCHAR(50),
    capacity       INTEGER      NOT NULL,
    enrolled_count INTEGER      NOT NULL DEFAULT 0,
    status         VARCHAR(20)  NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    created_by     UUID,
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_groups_capacity CHECK (capacity > 0),
    CONSTRAINT ck_groups_enrolled CHECK (enrolled_count >= 0 AND enrolled_count <= capacity),
    CONSTRAINT ck_groups_status CHECK (status IN ('FORMING', 'ACTIVE', 'CLOSED'))
);

CREATE INDEX idx_groups_course ON groups (course_id);
CREATE INDEX idx_groups_teacher ON groups (teacher_id);

CREATE TABLE group_schedules
(
    id         UUID PRIMARY KEY,
    group_id   UUID        NOT NULL REFERENCES groups (id) ON DELETE CASCADE,
    weekday    VARCHAR(10) NOT NULL,
    start_time TIME        NOT NULL,
    end_time   TIME        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_group_schedules_time CHECK (end_time > start_time)
);

CREATE INDEX idx_group_schedules_group ON group_schedules (group_id);

CREATE TABLE enrollments
(
    id         UUID PRIMARY KEY,
    group_id   UUID        NOT NULL REFERENCES groups (id),
    student_id UUID        NOT NULL,
    status     VARCHAR(20) NOT NULL,
    joined_at  DATE        NOT NULL,
    left_at    DATE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by UUID,
    version    BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT uk_enrollments_group_student UNIQUE (group_id, student_id),
    CONSTRAINT ck_enrollments_status CHECK (status IN ('ACTIVE', 'FROZEN', 'LEFT'))
);

CREATE INDEX idx_enrollments_student ON enrollments (student_id);

CREATE TABLE lessons
(
    id          UUID PRIMARY KEY,
    group_id    UUID         NOT NULL REFERENCES groups (id),
    lesson_date DATE         NOT NULL,
    topic       VARCHAR(200) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    created_by  UUID,
    version     BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_lessons_group_date ON lessons (group_id, lesson_date);

CREATE TABLE attendances
(
    id         UUID PRIMARY KEY,
    lesson_id  UUID        NOT NULL REFERENCES lessons (id),
    student_id UUID        NOT NULL,
    status     VARCHAR(10) NOT NULL,
    marked_by  UUID        NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_attendances_lesson_student UNIQUE (lesson_id, student_id),
    CONSTRAINT ck_attendances_status CHECK (status IN ('PRESENT', 'ABSENT', 'LATE'))
);

CREATE INDEX idx_attendances_student ON attendances (student_id);

-- Default grading schemes (BR-09). Thresholds live in config so they can change without code.
INSERT INTO grading_schemes (id, code, name, config, created_at, updated_at)
VALUES ('00000000-0000-0000-0000-000000000001', 'POINTS_100', '100 ball', '{}', now(), now()),
       ('00000000-0000-0000-0000-000000000002', 'FIVE_SCALE', '5 ballik',
        '{"thresholds": [{"min": 86, "grade": "5"}, {"min": 71, "grade": "4"}, {"min": 56, "grade": "3"}, {"min": 0, "grade": "2"}]}',
        now(), now()),
       ('00000000-0000-0000-0000-000000000003', 'CEFR', 'CEFR (A1-C2)',
        '{"thresholds": [{"min": 90, "grade": "C2"}, {"min": 80, "grade": "C1"}, {"min": 70, "grade": "B2"}, {"min": 60, "grade": "B1"}, {"min": 45, "grade": "A2"}, {"min": 0, "grade": "A1"}]}',
        now(), now()),
       ('00000000-0000-0000-0000-000000000004', 'PASS_FAIL', 'O''tdi / o''tmadi', '{"passMin": 60}', now(), now());
