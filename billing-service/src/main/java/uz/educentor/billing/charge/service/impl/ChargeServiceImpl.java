package uz.educentor.billing.charge.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.billing.charge.dto.ChargeResponse;
import uz.educentor.billing.charge.entity.Charge;
import uz.educentor.billing.charge.repository.ChargeRepository;
import uz.educentor.billing.charge.service.ChargeService;
import uz.educentor.billing.config.BillingProperties;
import uz.educentor.billing.config.BusinessCalendar;
import uz.educentor.billing.discount.service.DiscountService;
import uz.educentor.billing.domain.ChargeCalculator;
import uz.educentor.billing.domain.Money;
import uz.educentor.billing.domain.PaymentAllocator.OpenCharge;
import uz.educentor.billing.domain.PaymentStatus;
import uz.educentor.billing.domain.PaymentStatusResolver;
import uz.educentor.billing.domain.PaymentStatusResolver.Resolution;
import uz.educentor.billing.messaging.BillingEventPublisher;
import uz.educentor.billing.tariff.service.TariffService;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.groupreplica.GroupStudent;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ChargeServiceImpl implements ChargeService {

    private static final List<PaymentStatus> UNSETTLED = List.of(PaymentStatus.PENDING, PaymentStatus.PARTIAL,
            PaymentStatus.OVERDUE);

    private final ChargeRepository repository;
    private final TariffService tariffs;
    private final DiscountService discounts;
    private final ChargeCalculator calculator;
    private final PaymentStatusResolver resolver;
    private final BusinessCalendar calendar;
    private final BillingProperties properties;
    private final BillingEventPublisher events;

    @Override
    @Transactional
    public Optional<ChargeResponse> ensureCharge(GroupStudent enrollment, YearMonth period, LocalDate chargedFrom) {
        if (repository.existsByEnrollmentIdAndPeriod(enrollment.getEnrollmentId(), period.toString())) {
            return Optional.empty();
        }
        UUID groupId = enrollment.getId().groupId();
        UUID studentId = enrollment.getId().studentId();
        LocalDate firstDay = chargedFrom.isBefore(period.atDay(1)) ? period.atDay(1) : chargedFrom;
        var amount = calculator.calculate(tariffs.monthlyPrice(groupId, period),
                discounts.percentOn(studentId, firstDay), period, firstDay);
        Charge charge = new Charge();
        charge.setEnrollmentId(enrollment.getEnrollmentId());
        charge.setStudentId(studentId);
        charge.setGroupId(groupId);
        charge.setPeriod(period.toString());
        charge.setBaseAmount(amount.base());
        charge.setDiscountAmount(amount.discount());
        charge.setAmount(amount.amount());
        charge.setPaidAmount(Money.ZERO);
        charge.setDueDate(dueDate(period, firstDay));
        charge.setStatus(resolve(charge).status());
        Charge saved = repository.saveAndFlush(charge);
        events.paymentStatusChanged(saved, null, resolve(saved));
        return Optional.of(toResponse(saved));
    }

    @Override
    @Transactional
    public void freeze(UUID enrollmentId, YearMonth period) {
        repository.findByEnrollmentIdAndPeriod(enrollmentId, period.toString())
                .filter(charge -> !charge.isFrozen() && charge.getPaidAmount().signum() == 0)
                .ifPresent(charge -> {
                    charge.setFrozen(true);
                    refreshStatus(charge);
                });
    }

    @Override
    @Transactional
    public List<OpenCharge> openCharges(UUID studentId) {
        return repository.findOpen(studentId).stream()
                .map(c -> new OpenCharge(c.getId(), c.getPeriod(), c.getAmount().subtract(c.getPaidAmount())))
                .toList();
    }

    @Override
    @Transactional
    public ChargeResponse addPayment(UUID chargeId, BigDecimal amount) {
        Charge charge = getRequired(chargeId);
        charge.setPaidAmount(charge.getPaidAmount().add(amount));
        refreshStatus(charge);
        return toResponse(charge);
    }

    @Override
    @Transactional
    public int recalculateStatuses() {
        int changed = 0;
        for (Charge charge : repository.findByStatusIn(UNSETTLED)) {
            if (refreshStatus(charge)) {
                changed++;
            }
        }
        return changed;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChargeResponse> ofStudent(UUID studentId) {
        return repository.findByStudentIdOrderByPeriodAsc(studentId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChargeResponse> ofGroup(UUID groupId, YearMonth period) {
        return repository.findByGroupIdAndPeriod(groupId, period.toString()).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChargeResponse> ofPeriod(YearMonth period) {
        return repository.findByPeriod(period.toString()).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChargeResponse> debtors(UUID groupId, YearMonth period, int minDays, Pageable pageable) {
        LocalDate today = calendar.today();
        return repository.findDebtors(today, today.minusDays(Math.max(minDays, 0)), groupId,
                period == null ? null : period.toString(), pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ChargeResponse get(UUID chargeId) {
        return toResponse(getRequired(chargeId));
    }

    /** Joined after the usual due day: the same number of days to pay, counted from the first charged day. */
    private LocalDate dueDate(YearMonth period, LocalDate firstDay) {
        LocalDate usual = period.atDay(properties.dueDay());
        return firstDay.isAfter(usual) ? firstDay.plusDays(properties.dueDay() - 1L) : usual;
    }

    private boolean refreshStatus(Charge charge) {
        Resolution resolution = resolve(charge);
        PaymentStatus previous = charge.getStatus();
        if (previous == resolution.status()) {
            return false;
        }
        charge.setStatus(resolution.status());
        repository.save(charge);
        events.paymentStatusChanged(charge, previous, resolution);
        return true;
    }

    private Resolution resolve(Charge charge) {
        return resolver.resolve(charge.isFrozen(), charge.getAmount(), charge.getPaidAmount(), charge.getDueDate(),
                calendar.today());
    }

    private Charge getRequired(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Charge", id));
    }

    private ChargeResponse toResponse(Charge c) {
        Resolution r = resolve(c);
        return new ChargeResponse(c.getId(), c.getEnrollmentId(), c.getStudentId(), c.getGroupId(), c.getPeriod(),
                c.getBaseAmount(), c.getDiscountAmount(), c.getAmount(), c.getPaidAmount(), r.debt(), c.getDueDate(),
                r.status(), r.overdueDays());
    }
}
