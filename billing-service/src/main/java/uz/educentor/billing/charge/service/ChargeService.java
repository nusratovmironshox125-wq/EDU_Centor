package uz.educentor.billing.charge.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.billing.charge.dto.ChargeResponse;
import uz.educentor.billing.domain.PaymentAllocator.OpenCharge;
import uz.educentor.common.groupreplica.GroupStudent;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChargeService {

    /**
     * Creates the charge of an enrollment for a period unless it exists (BR-02, BR-03).
     *
     * @param chargedFrom first day the student pays for (join or re-activation day); earlier days are free
     * @return the new charge, or empty when it already existed
     */
    Optional<ChargeResponse> ensureCharge(GroupStudent enrollment, YearMonth period, LocalDate chargedFrom);

    /** Freezes the period's charge of an enrollment if nothing is paid on it yet. */
    void freeze(UUID enrollmentId, YearMonth period);

    List<OpenCharge> openCharges(UUID studentId);

    /** Adds an allocated part of a payment to a charge and refreshes its status. */
    ChargeResponse addPayment(UUID chargeId, BigDecimal amount);

    /** Recomputes the status of every unpaid charge; returns how many changed. */
    int recalculateStatuses();

    List<ChargeResponse> ofStudent(UUID studentId);

    List<ChargeResponse> ofGroup(UUID groupId, YearMonth period);

    List<ChargeResponse> ofPeriod(YearMonth period);

    Page<ChargeResponse> debtors(UUID groupId, YearMonth period, int minDays, Pageable pageable);

    ChargeResponse get(UUID chargeId);
}
