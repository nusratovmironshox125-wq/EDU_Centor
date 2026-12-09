package uz.educentor.billing.payment.repository;

import org.springframework.data.jpa.domain.Specification;
import uz.educentor.billing.payment.entity.Payment;
import uz.educentor.billing.payment.entity.PaymentMethod;

import java.time.Instant;
import java.util.UUID;

public final class PaymentSpecifications {

    private PaymentSpecifications() {
    }

    public static Specification<Payment> filter(UUID studentId, Instant from, Instant to, PaymentMethod method) {
        return (root, query, cb) -> {
            var predicate = cb.conjunction();
            if (studentId != null) {
                predicate = cb.and(predicate, cb.equal(root.get("studentId"), studentId));
            }
            if (from != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("paidAt"), from));
            }
            if (to != null) {
                predicate = cb.and(predicate, cb.lessThan(root.get("paidAt"), to));
            }
            if (method != null) {
                predicate = cb.and(predicate, cb.equal(root.get("method"), method));
            }
            return predicate;
        };
    }
}
