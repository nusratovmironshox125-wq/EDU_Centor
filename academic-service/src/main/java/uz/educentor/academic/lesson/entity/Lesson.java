package uz.educentor.academic.lesson.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.academic.group.entity.Group;
import uz.educentor.common.persistence.AuditableEntity;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "lessons")
public class Lesson extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false, updatable = false)
    private Group group;

    @Column(name = "lesson_date", nullable = false)
    private LocalDate lessonDate;

    @Column(name = "topic", nullable = false, length = 200)
    private String topic;
}
