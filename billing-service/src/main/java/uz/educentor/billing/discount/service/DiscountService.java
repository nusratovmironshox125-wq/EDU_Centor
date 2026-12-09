package uz.educentor.billing.discount.service;

import uz.educentor.billing.discount.dto.DiscountRequest;
import uz.educentor.billing.discount.dto.DiscountResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface DiscountService {

    DiscountResponse create(DiscountRequest request);

    void delete(UUID id);

    List<DiscountResponse> ofStudent(UUID studentId);

    /** Largest discount active on the date; discounts do not add up (ADR 0006). Zero if none. */
    BigDecimal percentOn(UUID studentId, LocalDate date);
}
