package uz.educentor.media.progress.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.BaseEntity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Stored watch progress of one student on one video (BR-11).
 */
@Getter
@Setter
@Entity
@Table(name = "video_progress")
public class VideoProgress extends BaseEntity {

    @Column(name = "video_id", nullable = false, updatable = false)
    private UUID videoId;

    @Column(name = "student_id", nullable = false, updatable = false)
    private UUID studentId;

    @Column(name = "last_position_sec", nullable = false)
    private int lastPositionSec;

    @Column(name = "duration_sec")
    private Integer durationSec;

    @Column(name = "max_watched_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal maxWatchedPercent = BigDecimal.ZERO;

    @Column(name = "completed", nullable = false)
    private boolean completed;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "last_watched_at", nullable = false)
    private Instant lastWatchedAt;

    @Column(name = "last_event_date")
    private LocalDate lastEventDate;
}
