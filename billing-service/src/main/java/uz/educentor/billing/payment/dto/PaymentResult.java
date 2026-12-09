package uz.educentor.billing.payment.dto;

/**
 * @param replayed {@code true} when the Idempotency-Key was seen before and the stored payment is returned
 */
public record PaymentResult(PaymentResponse payment, boolean replayed) {
}
