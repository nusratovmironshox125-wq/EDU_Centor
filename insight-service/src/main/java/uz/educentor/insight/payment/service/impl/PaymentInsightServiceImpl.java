package uz.educentor.insight.payment.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.insight.payment.dto.PaymentStatusFact;
import uz.educentor.insight.payment.dto.PaymentStatusRow;
import uz.educentor.insight.payment.repository.PaymentViewRepository;
import uz.educentor.insight.payment.service.PaymentInsightService;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentInsightServiceImpl implements PaymentInsightService {

    private final PaymentViewRepository repository;

    @Override
    @Transactional
    public void apply(PaymentStatusFact fact, Instant at) {
        repository.upsert(fact, at);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentStatusRow> ofStudent(UUID studentId) {
        return repository.ofStudent(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentStatusRow> ofGroups(Collection<UUID> groupIds) {
        return groupIds == null ? repository.all() : repository.ofGroups(groupIds);
    }
}
