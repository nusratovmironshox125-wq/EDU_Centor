package uz.educentor.billing.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import uz.educentor.billing.payment.entity.PaymentAllocation;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PaymentAllocationRepository extends JpaRepository<PaymentAllocation, UUID> {

    List<PaymentAllocation> findByPaymentId(UUID paymentId);

    List<PaymentAllocation> findByPaymentIdIn(Collection<UUID> paymentIds);
}
