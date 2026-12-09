package uz.educentor.billing.payment.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.billing.payment.dto.PaymentRequest;
import uz.educentor.billing.payment.dto.PaymentResponse;
import uz.educentor.billing.payment.dto.PaymentResult;
import uz.educentor.billing.payment.entity.PaymentMethod;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PaymentService {

    /** BR-06: the same Idempotency-Key never records a second payment. */
    PaymentResult record(String idempotencyKey, PaymentRequest request);

    Page<PaymentResponse> search(UUID studentId, Instant from, Instant to, PaymentMethod method, Pageable pageable);

    List<PaymentResponse> ofStudent(UUID studentId);

    PaymentResponse get(UUID paymentId);

    /** Spends a student's credit (unallocated payments) on open charges, oldest first. */
    void applyCredit(UUID studentId);

    /** {@link #applyCredit} for every student with credit. */
    void applyAllCredits();
}
