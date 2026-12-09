package uz.educentor.media.video.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.BaseEntity;

import java.util.UUID;

/**
 * A video of a group (FR-16): an uploaded file or an external link.
 */
@Getter
@Setter
@Entity
@Table(name = "videos")
public class Video extends BaseEntity {

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Column(name = "lesson_id")
    private UUID lessonId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20, updatable = false)
    private VideoSource source;

    @Column(name = "file_key", length = 500, updatable = false)
    private String fileKey;

    @Column(name = "content_type", length = 150, updatable = false)
    private String contentType;

    @Column(name = "size_bytes", updatable = false)
    private Long sizeBytes;

    @Column(name = "external_url", length = 1000, updatable = false)
    private String externalUrl;

    @Column(name = "duration_sec")
    private Integer durationSec;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private VideoStatus status;

    @Column(name = "uploaded_by", nullable = false, updatable = false)
    private UUID uploadedBy;
}
