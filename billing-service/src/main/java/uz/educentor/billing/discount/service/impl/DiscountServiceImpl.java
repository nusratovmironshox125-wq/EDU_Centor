package uz.educentor.billing.discount.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.billing.discount.dto.DiscountRequest;
import uz.educentor.billing.discount.dto.DiscountResponse;
import uz.educentor.billing.discount.entity.Discount;
import uz.educentor.billing.discount.repository.DiscountRepository;
import uz.educentor.billing.discount.service.DiscountService;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.security.Role;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DiscountServiceImpl implements DiscountService {

    private final DiscountRepository repository;
    private final UserDirectory users;

    @Override
    @Transactional
    public DiscountResponse create(DiscountRequest request) {
        users.requireActive(request.studentId(), Role.STUDENT);
        if (request.validUntil() != null && request.validUntil().isBefore(request.validFrom())) {
            throw new BusinessException("validUntil can not be before validFrom");
        }
        Discount discount = new Discount();
        discount.setStudentId(request.studentId());
        discount.setType(request.type());
        discount.setPercent(request.percent());
        discount.setValidFrom(request.validFrom());
        discount.setValidUntil(request.validUntil());
        discount.setNote(request.note());
        return toResponse(repository.save(discount));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        repository.delete(repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Discount", id)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DiscountResponse> ofStudent(UUID studentId) {
        return repository.findByStudentIdOrderByValidFromDesc(studentId).stream()
                .map(DiscountServiceImpl::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal percentOn(UUID studentId, LocalDate date) {
        return repository.findByStudentIdOrderByValidFromDesc(studentId).stream()
                .filter(d -> d.isActiveOn(date))
                .map(Discount::getPercent)
                .max(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);
    }

    private static DiscountResponse toResponse(Discount d) {
        return new DiscountResponse(d.getId(), d.getStudentId(), d.getType(), d.getPercent(), d.getValidFrom(),
                d.getValidUntil(), d.getNote());
    }
}
