package uz.educentor.billing.tariff.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.billing.config.BusinessCalendar;
import uz.educentor.billing.tariff.dto.TariffRequest;
import uz.educentor.billing.tariff.dto.TariffResponse;
import uz.educentor.billing.tariff.entity.Tariff;
import uz.educentor.billing.tariff.repository.TariffRepository;
import uz.educentor.billing.tariff.service.TariffService;
import uz.educentor.common.exception.ConflictException;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.groupreplica.GroupRef;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TariffServiceImpl implements TariffService {

    private final TariffRepository repository;
    private final GroupDirectory groups;
    private final BusinessCalendar calendar;

    @Override
    @Transactional(readOnly = true)
    public List<TariffResponse> list() {
        Map<UUID, List<Tariff>> byGroup = repository.findAllByOrderByValidFromDesc().stream()
                .collect(Collectors.groupingBy(Tariff::getGroupId));
        return groups.allGroups().stream()
                .sorted(Comparator.comparing(GroupRef::getName))
                .map(group -> toResponse(group, byGroup.getOrDefault(group.getId(), List.of())))
                .toList();
    }

    @Override
    @Transactional
    public TariffResponse create(TariffRequest request) {
        GroupRef group = groups.requireGroup(request.groupId());
        if (repository.findByGroupIdAndValidFrom(request.groupId(), request.validFrom()).isPresent()) {
            throw new ConflictException("The group already has a tariff from " + request.validFrom());
        }
        Tariff tariff = new Tariff();
        tariff.setGroupId(request.groupId());
        tariff.setMonthlyPrice(request.monthlyPrice());
        tariff.setValidFrom(request.validFrom());
        tariff.setNote(request.note());
        repository.saveAndFlush(tariff);
        return toResponse(group, repository.findByGroupIdOrderByValidFromDesc(group.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal monthlyPrice(UUID groupId, YearMonth period) {
        return repository.findFirstByGroupIdAndValidFromLessThanEqualOrderByValidFromDesc(groupId, period.toString())
                .map(Tariff::getMonthlyPrice)
                .orElseGet(() -> groups.requireGroup(groupId).getMonthlyPrice());
    }

    private TariffResponse toResponse(GroupRef group, List<Tariff> tariffs) {
        String current = calendar.currentPeriod().toString();
        BigDecimal currentPrice = tariffs.stream()
                .filter(t -> t.getValidFrom().compareTo(current) <= 0)
                .findFirst()
                .map(Tariff::getMonthlyPrice)
                .orElse(group.getMonthlyPrice());
        return new TariffResponse(group.getId(), group.getName(), group.getCourseName(), group.getMonthlyPrice(),
                currentPrice, tariffs.stream()
                .map(t -> new TariffResponse.Override(t.getId(), t.getMonthlyPrice(), t.getValidFrom(), t.getNote()))
                .toList());
    }
}
