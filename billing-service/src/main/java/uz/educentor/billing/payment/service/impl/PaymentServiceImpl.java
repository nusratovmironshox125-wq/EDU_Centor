package uz.educentor.billing.payment.service.impl;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import uz.educentor.billing.charge.service.ChargeService;
import uz.educentor.billing.domain.Money;
import uz.educentor.billing.domain.PaymentAllocator;
import uz.educentor.billing.domain.PaymentAllocator.AllocationPlan;
import uz.educentor.billing.messaging.BillingEventPublisher;
import uz.educentor.billing.payment.dto.PaymentRequest;
import uz.educentor.billing.payment.dto.PaymentResponse;
import uz.educentor.billing.payment.dto.PaymentResult;
import uz.educentor.billing.payment.entity.Payment;
import uz.educentor.billing.payment.entity.PaymentAllocation;
import uz.educentor.billing.payment.entity.PaymentMethod;
import uz.educentor.billing.payment.repository.PaymentAllocationRepository;
import uz.educentor.billing.payment.repository.PaymentRepository;
import uz.educentor.billing.payment.repository.PaymentSpecifications;
import uz.educentor.billing.payment.service.PaymentService;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class PaymentServiceImpl implements PaymentService {

    private static final int MAX_KEY_LENGTH = 100;

    private final PaymentRepository payments;
    private final PaymentAllocationRepository allocations;
    private final ChargeService charges;
    private final PaymentAllocator allocator;
    private final UserDirectory users;
    private final CurrentUserProvider currentUser;
    private final BillingEventPublisher events;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public PaymentServiceImpl(PaymentRepository payments, PaymentAllocationRepository allocations,
                              ChargeService charges, PaymentAllocator allocator, UserDirectory users,
                              CurrentUserProvider currentUser, BillingEventPublisher events, Clock clock,
                              PlatformTransactionManager transactionManager) {
        this.payments = payments;
        this.allocations = allocations;
        this.charges = charges;
        this.allocator = allocator;
        this.users = users;
        this.currentUser = currentUser;
        this.events = events;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public PaymentResult record(String idempotencyKey, PaymentRequest request) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > MAX_KEY_LENGTH) {
            throw new BusinessException("Idempotency-Key header is required (1-" + MAX_KEY_LENGTH + " characters)");
        }
        String hash = hash(request);
        var existing = payments.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return replay(existing.get(), hash);
        }
        UUID receivedBy = currentUser.current().id();
        try {
            return new PaymentResult(transaction.execute(status -> create(idempotencyKey, hash, request, receivedBy)),
                    false);
        } catch (DataIntegrityViolationException ex) {
            // a parallel request with the same key won the race
            return replay(payments.findByIdempotencyKey(idempotencyKey).orElseThrow(() -> ex), hash);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PaymentResponse> search(UUID studentId, Instant from, Instant to, PaymentMethod method,
                                        Pageable pageable) {
        Page<Payment> page = payments.findAll(PaymentSpecifications.filter(studentId, from, to, method), pageable);
        return page.map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> ofStudent(UUID studentId) {
        return payments.findByStudentIdOrderByPaidAtDesc(studentId).stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse get(UUID paymentId) {
        return toResponse(payments.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId)));
    }

    @Override
    @Transactional
    public void applyCredit(UUID studentId) {
        for (Payment payment : payments.findWithCredit(studentId)) {
            AllocationPlan plan = allocator.allocate(payment.getUnallocated(), charges.openCharges(studentId));
            if (plan.allocations().isEmpty()) {
                return;
            }
            allocate(payment, plan);
        }
    }

    @Override
    @Transactional
    public void applyAllCredits() {
        payments.findStudentsWithCredit().forEach(this::applyCredit);
    }

    private PaymentResponse create(String key, String hash, PaymentRequest request, UUID receivedBy) {
        users.requireActive(request.studentId(), Role.STUDENT);
        Payment payment = new Payment();
        payment.setStudentId(request.studentId());
        payment.setAmount(Money.of(request.amount()));
        payment.setUnallocated(payment.getAmount());
        payment.setMethod(request.method());
        payment.setPaidAt(request.paidAt() != null ? request.paidAt()
                : Instant.now(clock).truncatedTo(ChronoUnit.MICROS));
        payment.setReceivedBy(receivedBy);
        payment.setIdempotencyKey(key);
        payment.setRequestHash(hash);
        payment.setNote(request.note());
        payments.saveAndFlush(payment);
        allocate(payment, allocator.allocate(payment.getAmount(), charges.openCharges(request.studentId())));
        PaymentResponse response = toResponse(payment);
        events.paymentReceived(response);
        return response;
    }

    private void allocate(Payment payment, AllocationPlan plan) {
        for (PaymentAllocator.Allocation part : plan.allocations()) {
            PaymentAllocation allocation = new PaymentAllocation();
            allocation.setPaymentId(payment.getId());
            allocation.setChargeId(part.chargeId());
            allocation.setAmount(part.amount());
            allocations.save(allocation);
            charges.addPayment(part.chargeId(), part.amount());
        }
        payment.setUnallocated(plan.remaining());
        payments.saveAndFlush(payment);
    }

    private PaymentResult replay(Payment payment, String hash) {
        if (!payment.getRequestHash().equals(hash)) {
            throw new ConflictException("Idempotency-Key was already used for a different payment");
        }
        return new PaymentResult(transaction.execute(status -> toResponse(payment)), true);
    }

    private PaymentResponse toResponse(Payment payment) {
        List<PaymentAllocation> parts = allocations.findByPaymentId(payment.getId());
        Map<UUID, String> periods = parts.stream().map(PaymentAllocation::getChargeId).distinct()
                .collect(Collectors.toMap(id -> id, id -> charges.get(id).period()));
        UserProfile student = users.findAll(List.of(payment.getStudentId())).get(payment.getStudentId());
        return new PaymentResponse(payment.getId(), payment.getStudentId(),
                student == null ? null : student.getFullName(), payment.getAmount(), payment.getUnallocated(),
                payment.getMethod(), payment.getPaidAt(), payment.getReceivedBy(), payment.getNote(),
                parts.stream().map(p -> new PaymentResponse.Allocation(p.getChargeId(), periods.get(p.getChargeId()),
                        p.getAmount())).toList());
    }

    private static String hash(PaymentRequest request) {
        String canonical = String.join("|", request.studentId().toString(),
                request.amount().stripTrailingZeros().toPlainString(), request.method().name(),
                String.valueOf(request.paidAt()), String.valueOf(request.note()));
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
