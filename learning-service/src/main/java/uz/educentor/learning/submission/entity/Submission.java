package uz.educentor.learning.submission.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.BaseEntity;

import java.time.Instant;
import java.util.UUID;

/**
 * One version of a student's answer. A new submission adds a new version, older ones are kept (FR-12).
 */
@Getter
@Setter
@Entity
@Table(name = "submissions")
public class Submission extends BaseEntity {

    @Column(name = "assignment_id", nullable = false, updatable = false)
    private UUID assignmentId;

    @Column(name = "student_id", nullable = false, updatable = false)
    private UUID studentId;

    @Column(name = "version", nullable = false, updatable = false)
    private int version;

    @Column(name = "text_content", updatable = false)
    private String textContent;

    @Column(name = "link", length = 1000, updatable = false)
    private String link;

    @Column(name = "file_key", length = 500, updatable = false)
    private String fileKey;

    @Column(name = "file_name", length = 255, updatable = false)
    private String fileName;

    @Column(name = "content_type", length = 150, updatable = false)
    private String contentType;

    @Column(name = "size_bytes", updatable = false)
    private Long sizeBytes;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "is_late", nullable = false, updatable = false)
    private boolean late;
}
