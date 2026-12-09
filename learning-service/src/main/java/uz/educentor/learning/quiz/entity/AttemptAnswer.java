package uz.educentor.learning.quiz.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import uz.educentor.common.persistence.BaseEntity;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "attempt_answers")
public class AttemptAnswer extends BaseEntity {

    @Column(name = "attempt_id", nullable = false, updatable = false)
    private UUID attemptId;

    @Column(name = "question_id", nullable = false, updatable = false)
    private UUID questionId;

    @Column(name = "option_id", nullable = false)
    private UUID optionId;
}
