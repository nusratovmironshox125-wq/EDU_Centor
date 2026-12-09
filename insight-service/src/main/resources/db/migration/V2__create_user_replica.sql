-- Replica of auth-service users and parent links (filled from edu.user events).
CREATE TABLE user_profiles
(
    id         UUID PRIMARY KEY,
    full_name  VARCHAR(150) NOT NULL,
    email      VARCHAR(150),
    role       VARCHAR(20)  NOT NULL,
    active     BOOLEAN      NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL
);

CREATE TABLE parent_children
(
    parent_id  UUID NOT NULL,
    student_id UUID NOT NULL,
    CONSTRAINT pk_parent_children PRIMARY KEY (parent_id, student_id)
);

CREATE INDEX idx_parent_children_student ON parent_children (student_id);
