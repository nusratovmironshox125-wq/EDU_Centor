CREATE TABLE assignments
(
    id          UUID PRIMARY KEY,
    group_id    UUID         NOT NULL,
    title       VARCHAR(200) NOT NULL,
    description TEXT,
    type        VARCHAR(10)  NOT NULL,
    deadline    TIMESTAMPTZ  NOT NULL,
    max_score   NUMERIC(6, 2) NOT NULL CHECK (max_score > 0),
    component   VARCHAR(20)  NOT NULL,
    created_by  UUID,
    version     BIGINT       NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_assignments_group ON assignments (group_id, deadline);

CREATE TABLE submissions
(
    id            UUID PRIMARY KEY,
    assignment_id UUID        NOT NULL REFERENCES assignments (id) ON DELETE CASCADE,
    student_id    UUID        NOT NULL,
    version       INT         NOT NULL,
    text_content  TEXT,
    link          VARCHAR(1000),
    file_key      VARCHAR(500),
    file_name     VARCHAR(255),
    content_type  VARCHAR(150),
    size_bytes    BIGINT,
    submitted_at  TIMESTAMPTZ NOT NULL,
    is_late       BOOLEAN     NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL,
    updated_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_submissions_version UNIQUE (assignment_id, student_id, version)
);

CREATE INDEX idx_submissions_student ON submissions (student_id);

CREATE TABLE quizzes
(
    id             UUID PRIMARY KEY,
    assignment_id  UUID        NOT NULL UNIQUE REFERENCES assignments (id) ON DELETE CASCADE,
    time_limit_min INT         NOT NULL CHECK (time_limit_min > 0),
    max_attempts   INT         NOT NULL CHECK (max_attempts > 0),
    created_at     TIMESTAMPTZ NOT NULL,
    updated_at     TIMESTAMPTZ NOT NULL
);

CREATE TABLE questions
(
    id         UUID PRIMARY KEY,
    quiz_id    UUID        NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    text       TEXT        NOT NULL,
    position   INT         NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_questions_quiz ON questions (quiz_id, position);

CREATE TABLE question_options
(
    id          UUID PRIMARY KEY,
    question_id UUID         NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    text        VARCHAR(500) NOT NULL,
    is_correct  BOOLEAN      NOT NULL,
    position    INT          NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_question_options_question ON question_options (question_id, position);

CREATE TABLE quiz_attempts
(
    id          UUID PRIMARY KEY,
    quiz_id     UUID        NOT NULL REFERENCES quizzes (id) ON DELETE CASCADE,
    student_id  UUID        NOT NULL,
    started_at  TIMESTAMPTZ NOT NULL,
    deadline_at TIMESTAMPTZ NOT NULL,
    finished_at TIMESTAMPTZ,
    score       NUMERIC(5, 2),
    status      VARCHAR(20) NOT NULL,
    version     BIGINT      NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_quiz_attempts_student ON quiz_attempts (quiz_id, student_id);
CREATE INDEX idx_quiz_attempts_open ON quiz_attempts (deadline_at) WHERE status = 'IN_PROGRESS';
-- at most one running attempt per student and quiz
CREATE UNIQUE INDEX uq_quiz_attempts_running ON quiz_attempts (quiz_id, student_id) WHERE status = 'IN_PROGRESS';

CREATE TABLE attempt_answers
(
    id          UUID PRIMARY KEY,
    attempt_id  UUID        NOT NULL REFERENCES quiz_attempts (id) ON DELETE CASCADE,
    question_id UUID        NOT NULL REFERENCES questions (id) ON DELETE CASCADE,
    option_id   UUID        NOT NULL REFERENCES question_options (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_attempt_answers UNIQUE (attempt_id, question_id)
);

CREATE TABLE grades
(
    id            UUID PRIMARY KEY,
    student_id    UUID         NOT NULL,
    group_id      UUID         NOT NULL,
    component     VARCHAR(20)  NOT NULL,
    source_type   VARCHAR(20)  NOT NULL,
    source_id     UUID         NOT NULL,
    title         VARCHAR(200) NOT NULL,
    value_percent NUMERIC(5, 2) NOT NULL CHECK (value_percent BETWEEN 0 AND 100),
    graded_by     UUID,
    created_by    UUID,
    version       BIGINT       NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_grades_source UNIQUE (student_id, source_type, source_id)
);

CREATE INDEX idx_grades_group ON grades (group_id, student_id);
CREATE INDEX idx_grades_student ON grades (student_id);

CREATE TABLE grade_history
(
    id         UUID PRIMARY KEY,
    grade_id   UUID         NOT NULL REFERENCES grades (id) ON DELETE CASCADE,
    old_value  NUMERIC(5, 2),
    new_value  NUMERIC(5, 2) NOT NULL,
    changed_by UUID,
    changed_at TIMESTAMPTZ  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);

CREATE INDEX idx_grade_history_grade ON grade_history (grade_id, changed_at);
