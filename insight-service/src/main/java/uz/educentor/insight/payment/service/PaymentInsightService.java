package uz.educentor.insight.payment.service;

import uz.educentor.insight.payment.dto.PaymentStatusFact;
import uz.educentor.insight.payment.dto.PaymentStatusRow;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface PaymentInsightService {

    void apply(PaymentStatusFact fact, Instant at);

    List<PaymentStatusRow> ofStudent(UUID studentId);

    /** Every charge of the groups; null means all groups. */
    List<PaymentStatusRow> ofGroups(Collection<UUID> groupIds);
}
