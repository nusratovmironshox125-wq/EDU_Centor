package uz.educentor.academic.subject.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.AuditableEntity;

/**
 * A field of study: English, mathematics, Java, ...
 */
@Getter
@Setter
@Entity
@Table(name = "subjects")
public class Subject extends AuditableEntity {

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;
}
