package uz.educentor.billing.charge.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import uz.educentor.billing.charge.entity.Charge;
import uz.educentor.billing.domain.PaymentStatus;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChargeRepository extends JpaRepository<Charge, UUID> {

    boolean existsByEnrollmentIdAndPeriod(UUID enrollmentId, String period);

    Optional<Charge> findByEnrollmentIdAndPeriod(UUID enrollmentId, String period);

    List<Charge> findByStudentIdOrderByPeriodAsc(UUID studentId);

    List<Charge> findByGroupIdAndPeriod(UUID groupId, String period);

    List<Charge> findByPeriod(String period);

    List<Charge> findByStatusIn(Collection<PaymentStatus> statuses);

    /** Locked: two payments of one student can not spend the same debt twice. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select c from Charge c
            where c.studentId = :studentId and c.frozen = false and c.paidAmount < c.amount
            order by c.period, c.id""")
    List<Charge> findOpen(@Param("studentId") UUID studentId);

    /** Charges with debt whose due date is on or before {@code dueBefore} (BR-05 overdue). */
    @Query("""
            select c from Charge c
            where c.frozen = false and c.paidAmount < c.amount and c.dueDate < :today
              and c.dueDate <= :dueBefore
              and (:groupId is null or c.groupId = :groupId)
              and (:period is null or c.period = :period)""")
    Page<Charge> findDebtors(@Param("today") LocalDate today, @Param("dueBefore") LocalDate dueBefore,
                             @Param("groupId") UUID groupId, @Param("period") String period, Pageable pageable);
}
