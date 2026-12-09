-- Replica of academic-service groups and enrollments (filled from edu.group / edu.enrollment events).
CREATE TABLE group_refs
(
    id            UUID PRIMARY KEY,
    course_id     UUID           NOT NULL,
    course_name   VARCHAR(150)   NOT NULL,
    teacher_id    UUID           NOT NULL,
    name          VARCHAR(100)   NOT NULL,
    status        VARCHAR(20)    NOT NULL,
    scheme_code   VARCHAR(20)    NOT NULL,
    scheme_config JSONB          NOT NULL,
    weights       JSONB          NOT NULL,
    monthly_price NUMERIC(14, 2) NOT NULL,
    updated_at    TIMESTAMPTZ    NOT NULL
);

CREATE INDEX idx_group_refs_teacher ON group_refs (teacher_id);

CREATE TABLE group_students
(
    group_id      UUID        NOT NULL,
    student_id    UUID        NOT NULL,
    enrollment_id UUID        NOT NULL,
    status        VARCHAR(20) NOT NULL,
    joined_at     DATE        NOT NULL,
    left_at       DATE,
    monthly_price NUMERIC(14, 2),
    updated_at    TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_group_students PRIMARY KEY (group_id, student_id)
);

CREATE INDEX idx_group_students_student ON group_students (student_id);
