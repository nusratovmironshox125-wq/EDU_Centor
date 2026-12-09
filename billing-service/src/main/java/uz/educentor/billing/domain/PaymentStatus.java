package uz.educentor.billing.domain;

/**
 * BR-05 statuses of a charge. Teachers see only these (BR-15).
 */
public enum PaymentStatus {
    FROZEN,
    PAID,
    OVERDUE,
    PARTIAL,
    PENDING
}
