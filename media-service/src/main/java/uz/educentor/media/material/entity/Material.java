package uz.educentor.media.material.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.BaseEntity;

import java.util.UUID;

/**
 * A lesson material file of a group (FR-15). The file itself is in MinIO under {@code fileKey}.
 */
@Getter
@Setter
@Entity
@Table(name = "materials")
public class Material extends BaseEntity {

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "lesson_id")
    private UUID lessonId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "file_key", nullable = false, length = 500, updatable = false)
    private String fileKey;

    @Column(name = "file_name", nullable = false, length = 255, updatable = false)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 150, updatable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false, updatable = false)
    private long sizeBytes;

    @Column(name = "uploaded_by", nullable = false, updatable = false)
    private UUID uploadedBy;
}
