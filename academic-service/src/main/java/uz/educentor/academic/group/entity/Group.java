package uz.educentor.academic.group.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.academic.course.entity.Course;
import uz.educentor.common.persistence.AuditableEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A study group. {@code enrolledCount} is changed only by the atomic SQL in {@code GroupRepository} (BR-01),
 * never through the entity, so a stale entity can not overwrite it.
 */
@Getter
@Setter
@Entity(name = "StudyGroup")
@Table(name = "groups")
public class Group extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "teacher_id", nullable = false)
    private UUID teacherId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "room", length = 50)
    private String room;

    @Column(name = "capacity", nullable = false)
    private int capacity;

    @Setter(lombok.AccessLevel.NONE)
    @Column(name = "enrolled_count", nullable = false, updatable = false)
    private int enrolledCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private GroupStatus status;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("weekday ASC, startTime ASC")
    private List<GroupSchedule> schedule = new ArrayList<>();
}
