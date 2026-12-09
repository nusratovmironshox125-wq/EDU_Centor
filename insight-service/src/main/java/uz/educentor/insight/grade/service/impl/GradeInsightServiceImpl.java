package uz.educentor.insight.grade.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.insight.config.InsightProperties;
import uz.educentor.insight.domain.GradeTrendCalculator;
import uz.educentor.insight.grade.dto.GradeFact;
import uz.educentor.insight.grade.dto.GradeStatsRow;
import uz.educentor.insight.grade.repository.GradeRepository;
import uz.educentor.insight.grade.service.GradeInsightService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GradeInsightServiceImpl implements GradeInsightService {

    /** How many latest grades the dashboards show. */
    private static final int LAST_VALUES = 5;
    private static final String ASSIGNMENT_SOURCE = "ASSIGNMENT";

    private final GradeRepository repository;
    private final InsightProperties properties;
    private final Clock clock;

    @Override
    @Transactional
    public void apply(GradeFact fact, Instant at) {
        repository.upsert(fact, at);
        List<BigDecimal> values = repository.valuesOldestFirst(fact.studentId(), fact.groupId());
        repository.saveStats(new GradeStatsRow(fact.studentId(), fact.groupId(),
                GradeTrendCalculator.average(values), values.size(),
                List.copyOf(GradeTrendCalculator.last(values, LAST_VALUES)),
                GradeTrendCalculator.trend(values, properties.risk().gradeTrend().window())), Instant.now(clock));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GradeStatsRow> stats(UUID studentId, UUID groupId) {
        return repository.stats(studentId, groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, Map<UUID, GradeStatsRow>> statsOfGroups(Collection<UUID> groupIds) {
        Map<UUID, Map<UUID, GradeStatsRow>> result = new HashMap<>();
        repository.statsOfGroups(groupIds).forEach(row ->
                result.computeIfAbsent(row.studentId(), k -> new HashMap<>()).put(row.groupId(), row));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BigDecimal> valuesOldestFirst(UUID studentId, UUID groupId) {
        return repository.valuesOldestFirst(studentId, groupId);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> gradedAssignments(UUID studentId, UUID groupId) {
        return repository.gradedSources(studentId, groupId, ASSIGNMENT_SOURCE);
    }
}
