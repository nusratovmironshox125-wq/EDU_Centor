package uz.educentor.learning.quiz.entity;

public enum AttemptStatus {
    IN_PROGRESS,
    SUBMITTED,
    AUTO_SUBMITTED;

    public boolean isFinished() {
        return this != IN_PROGRESS;
    }
}
