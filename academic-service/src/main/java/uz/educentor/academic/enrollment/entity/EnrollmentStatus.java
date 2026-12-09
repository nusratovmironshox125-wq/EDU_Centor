package uz.educentor.academic.enrollment.entity;

/**
 * ACTIVE takes a seat; FROZEN and LEFT do not (BR-01).
 */
public enum EnrollmentStatus {
    ACTIVE,
    FROZEN,
    LEFT;

    public boolean holdsSeat() {
        return this == ACTIVE;
    }
}
