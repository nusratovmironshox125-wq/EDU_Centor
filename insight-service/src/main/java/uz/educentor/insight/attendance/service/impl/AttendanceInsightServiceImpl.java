package uz.educentor.insight.attendance.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.insight.attendance.dto.AttendanceFact;
import uz.educentor.insight.attendance.dto.AttendanceStatsRow;
import uz.educentor.insight.attendance.repository.AttendanceRepository;
import uz.educentor.insight.attendance.service.AttendanceInsightService;
import uz.educentor.insight.domain.AttendanceCalculator;
import uz.educentor.insight.domain.AttendanceMark;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AttendanceInsightServiceImpl implements AttendanceInsightService {

    private final AttendanceRepository repository;
    private final AttendanceCalculator calculator;
    private final Clock clock;

    @Override
    @Transactional
    public void apply(AttendanceFact fact, Instant at) {
        repository.upsert(fact, at);
        repository.saveStats(fact.studentId(), fact.groupId(),
                calculator.summarize(repository.marks(fact.studentId(), fact.groupId())), Instant.now(clock));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AttendanceStatsRow> stats(UUID studentId, UUID groupId) {
        return repository.stats(studentId, groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Map<UUID, AttendanceStatsRow>> statsOfGroups(Collection<UUID> groupIds) {
        Map<UUID, Map<UUID, AttendanceStatsRow>> result = new HashMap<>();
        repository.statsOfGroups(groupIds).forEach(row ->
                result.computeIfAbsent(row.studentId(), k -> new HashMap<>()).put(row.groupId(), row));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceMark> marks(UUID studentId, UUID groupId) {
        return repository.marks(studentId, groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceStatsRow> totalsBetween(Collection<UUID> groupIds, LocalDate from, LocalDate to) {
        return repository.totalsBetween(groupIds, from, to).stream()
                .map(r -> new AttendanceStatsRow(r.studentId(), r.groupId(), r.total(), r.present(), r.late(),
                        r.absent(), 0, calculator.percent(r.present(), r.late(), r.total())))
                .toList();
    }

    @Override
    public BigDecimal percent(int present, int late, int total) {
        return calculator.percent(present, late, total);
    }
}
