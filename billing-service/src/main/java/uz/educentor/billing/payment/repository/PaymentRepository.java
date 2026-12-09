package uz.educentor.billing.payment.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.billing.payment.entity.Payment;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID>, JpaSpecificationExecutor<Payment> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    List<Payment> findByStudentIdOrderByPaidAtDesc(UUID studentId);

    @Query("select p from Payment p where p.studentId = :studentId and p.unallocated > 0 order by p.paidAt, p.id")
    List<Payment> findWithCredit(@Param("studentId") UUID studentId);

    @Query("select distinct p.studentId from Payment p where p.unallocated > 0")
    List<UUID> findStudentsWithCredit();
}
